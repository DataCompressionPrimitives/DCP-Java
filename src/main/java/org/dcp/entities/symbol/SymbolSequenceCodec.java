/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import static org.dcp.entities.Constants.BITS_IN_AN_INT;
import static org.dcp.entities.Constants.BITS_IN_A_SHORT;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Canonical Huffman codec for sequences of unique {@link Symbol} instances.
 *
 * <p>An {@link Iterable} of a single symbol type is accepted directly, so a DNA strand can be
 * compressed as {@code Iterable<DNASymbol>} without converting it to bytes first. Symbols are
 * identified by {@link Symbol#indexValue()} and reconstructed with the supplied factory.
 */
public final class SymbolSequenceCodec<T extends Symbol> {

  private static final int MAXIMUM_CODE_BITS = 62;

  private final IntFunction<T> symbolFactory;
  private final ToIntFunction<T> symbolKey;

  public SymbolSequenceCodec(final IntFunction<T> symbolFactory) {
    this(symbolFactory, Symbol::key);
  }

  public SymbolSequenceCodec(final IntFunction<T> symbolFactory, final ToIntFunction<T> symbolKey) {
    if (symbolFactory == null || symbolKey == null) {
      throw new IllegalArgumentException("Symbol factory and key must not be null.");
    }
    this.symbolFactory = symbolFactory;
    this.symbolKey = symbolKey;
  }

  private static final class Entry<T extends Symbol> {
    final int index;
    final long weight;
    int codeLength;
    long code;

    Entry(final int index, final long weight) {
      this.index = index;
      this.weight = weight;
    }
  }

  private static final class TreeNode<T extends Symbol> {
    final long weight;
    final int minimumIndex;
    Entry<T> entry;
    TreeNode<T> zero;
    TreeNode<T> one;

    TreeNode(final long weight, final int minimumIndex) {
      this.weight = weight;
      this.minimumIndex = minimumIndex;
    }

    boolean isLeaf() {
      return entry != null;
    }
  }

  public void writeTo(final BitOutputStream output, final Iterable<T> symbols) {
    if (symbols == null) {
      throw new IllegalArgumentException("Symbol sequence must not be null.");
    }
    final TreeMap<Integer, Long> frequencies = new TreeMap<>();
    int symbolCount = 0;
    for (final T symbol : symbols) {
      if (symbol == null) {
        throw new IllegalArgumentException("Symbol sequence must not contain null.");
      }
      frequencies.merge(symbolKey.applyAsInt(symbol), 1L, Long::sum);
      symbolCount++;
    }
    new UnsignedInteger(symbolCount, BITS_IN_AN_INT).writeTo(output);
    if (symbolCount == 0) return;

    final List<Entry<T>> entries = new ArrayList<>(frequencies.size());
    for (final Map.Entry<Integer, Long> frequency : frequencies.entrySet()) {
      entries.add(new Entry<>(frequency.getKey(), frequency.getValue()));
    }
    new UnsignedInteger(entries.size(), BITS_IN_AN_INT).writeTo(output);

    final PriorityQueue<TreeNode<T>> queue =
        new PriorityQueue<>(
            Comparator.comparingLong((TreeNode<T> node) -> node.weight)
                .thenComparingInt(node -> node.minimumIndex));
    for (final Entry<T> entry : entries) {
      final TreeNode<T> leaf = new TreeNode<>(entry.weight, entry.index);
      leaf.entry = entry;
      queue.add(leaf);
    }
    while (queue.size() > 1) {
      final TreeNode<T> zero = queue.poll();
      final TreeNode<T> one = queue.poll();
      final TreeNode<T> parent =
          new TreeNode<>(zero.weight + one.weight, Math.min(zero.minimumIndex, one.minimumIndex));
      parent.zero = zero;
      parent.one = one;
      queue.add(parent);
    }
    if (queue.size() == 1) {
      assignCodeLengths(queue.peek(), 0);
    }
    for (final Entry<T> entry : entries) {
      if (entry.codeLength == 0) {
        entry.codeLength = 1;
      }
      if (entry.codeLength > MAXIMUM_CODE_BITS) {
        throw new IllegalArgumentException("Symbol Huffman code is too deep.");
      }
      new UnsignedInteger(entry.index & 0xFFFFFFFFL, BITS_IN_AN_INT).writeTo(output);
      new UnsignedInteger(entry.codeLength, BITS_IN_A_SHORT).writeTo(output);
    }

    final List<Entry<T>> codeOrder = new ArrayList<>(entries);
    codeOrder.sort(
        Comparator.comparingInt((Entry<T> entry) -> entry.codeLength)
            .thenComparingInt(entry -> entry.index));
    long nextCode = 0;
    int previousLength = 0;
    for (final Entry<T> entry : codeOrder) {
      nextCode <<= entry.codeLength - previousLength;
      entry.code = nextCode;
      if (entry.codeLength < MAXIMUM_CODE_BITS && nextCode >= (1L << entry.codeLength)) {
        throw new IllegalArgumentException("Symbol Huffman table overflows.");
      }
      nextCode++;
      previousLength = entry.codeLength;
    }

    final Map<Integer, Entry<T>> byIndex = new HashMap<>();
    for (final Entry<T> entry : entries) {
      byIndex.put(entry.index, entry);
    }
    for (final T symbol : symbols) {
      final Entry<T> entry = byIndex.get(symbolKey.applyAsInt(symbol));
      if (entry == null) {
        throw new IllegalArgumentException("Symbol sequence changed during encoding.");
      }
      for (int bitIndex = entry.codeLength - 1; bitIndex >= 0; bitIndex--) {
        output.writeBit(((entry.code >>> bitIndex) & 1L) != 0 ? Bit.TRUE : Bit.FALSE);
      }
    }
  }

  public List<T> readFrom(final BitInputStream input) {
    final long symbolCountLong = new UnsignedInteger(BITS_IN_AN_INT).readFrom(input).value();
    if (symbolCountLong < 0 || symbolCountLong > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Symbol count out of range: %d", symbolCountLong));
    }
    final int symbolCount = (int) symbolCountLong;
    final List<T> result = new ArrayList<>(symbolCount);
    if (symbolCount == 0) return result;

    final long alphabetSizeLong = new UnsignedInteger(BITS_IN_AN_INT).readFrom(input).value();
    if (alphabetSizeLong < 1 || alphabetSizeLong > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Symbol alphabet size out of range: %d", alphabetSizeLong));
    }
    final int alphabetSize = (int) alphabetSizeLong;
    final List<Entry<T>> entries = new ArrayList<>(alphabetSize);
    for (int index = 0; index < alphabetSize; index++) {
      final int symbolIndex = (int) new UnsignedInteger(BITS_IN_AN_INT).readFrom(input).value();
      final int codeLength = (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(input).value();
      if (codeLength < 1 || codeLength > MAXIMUM_CODE_BITS) {
        throw new IllegalArgumentException(
            String.format("Invalid symbol code length: %d", codeLength));
      }
      final Entry<T> entry = new Entry<>(symbolIndex, codeLength);
      entry.codeLength = codeLength;
      entries.add(entry);
    }

    final List<Entry<T>> codeOrder = new ArrayList<>(entries);
    codeOrder.sort(
        Comparator.comparingInt((Entry<T> entry) -> entry.codeLength)
            .thenComparingInt(entry -> entry.index));
    long nextCode = 0;
    int previousLength = 0;
    for (final Entry<T> entry : codeOrder) {
      nextCode <<= entry.codeLength - previousLength;
      entry.code = nextCode;
      if (entry.codeLength < MAXIMUM_CODE_BITS && nextCode >= (1L << entry.codeLength)) {
        throw new IllegalArgumentException("Symbol Huffman table overflows.");
      }
      nextCode++;
      previousLength = entry.codeLength;
    }

    final TreeNode<T> root = new TreeNode<>(0L, 0);
    for (final Entry<T> entry : codeOrder) {
      TreeNode<T> node = root;
      for (int bitIndex = entry.codeLength - 1; bitIndex >= 0; bitIndex--) {
        final boolean bit = ((entry.code >>> bitIndex) & 1L) != 0;
        if (node.isLeaf()) {
          throw new IllegalArgumentException("Symbol Huffman table has a prefix conflict.");
        }
        if (bit) {
          if (node.one == null) node.one = new TreeNode<>(0L, 0);
          node = node.one;
        } else {
          if (node.zero == null) node.zero = new TreeNode<>(0L, 0);
          node = node.zero;
        }
      }
      if (node.isLeaf() || node.zero != null || node.one != null) {
        throw new IllegalArgumentException("Symbol Huffman table has duplicate codes.");
      }
      node.entry = entry;
    }

    for (int index = 0; index < symbolCount; index++) {
      TreeNode<T> node = root;
      while (!node.isLeaf()) {
        node = input.readBit().value() ? node.one : node.zero;
        if (node == null) {
          throw new IllegalArgumentException("Symbol sequence truncated.");
        }
      }
      final T symbol = symbolFactory.apply(node.entry.index);
      if (symbol == null) {
        throw new IllegalArgumentException(
            String.format("Symbol factory returned null for index: %d", node.entry.index));
      }
      result.add(symbol);
    }
    return result;
  }

  private static <T extends Symbol> void assignCodeLengths(
      final TreeNode<T> node, final int depth) {
    if (node == null) return;
    if (node.isLeaf()) {
      node.entry.codeLength = depth;
      return;
    }
    assignCodeLengths(node.zero, depth + 1);
    assignCodeLengths(node.one, depth + 1);
  }
}

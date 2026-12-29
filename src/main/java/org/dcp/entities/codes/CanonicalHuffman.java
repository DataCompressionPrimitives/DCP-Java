/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Shared canonical Huffman code builder for dense byte and sparse symbol alphabets.
 *
 * <p>Codes are assigned canonically by length then symbol value, making the table compact and
 * interoperable without serializing a full binary tree.
 */
public final class CanonicalHuffman {

  public static final int MAXIMUM_CODE_BITS = 62;

  private CanonicalHuffman() {}

  private static final class Node {
    int symbol = -1;
    Node zero;
    Node one;

    boolean isLeaf() {
      return symbol >= 0;
    }
  }

  private static final class TreeNode {
    final long weight;
    final int minimumSymbol;
    final Node node;
    final TreeNode zero;
    final TreeNode one;

    TreeNode(
        final long weight,
        final int minimumSymbol,
        final Node node,
        final TreeNode zero,
        final TreeNode one) {
      this.weight = weight;
      this.minimumSymbol = minimumSymbol;
      this.node = node;
      this.zero = zero;
      this.one = one;
    }
  }

  public static final class Table {
    private final int[] symbols;
    private final int[] lengths;
    private final long[] codes;
    private final Map<Integer, Integer> indexBySymbol;
    private final Node root;
    private final int maximumLength;

    private Table(
        final int[] symbols,
        final int[] lengths,
        final long[] codes,
        final Node root,
        final int maximumLength) {
      this.symbols = symbols;
      this.lengths = lengths;
      this.codes = codes;
      this.indexBySymbol = new HashMap<>();
      for (int index = 0; index < symbols.length; index++) {
        indexBySymbol.put(symbols[index], index);
      }
      this.root = root;
      this.maximumLength = maximumLength;
    }

    public int symbolCount() {
      return symbols.length;
    }

    public int symbolAt(final int index) {
      return symbols[index];
    }

    public int lengthAt(final int index) {
      return lengths[index];
    }

    public int codeLength(final int symbol) {
      final Integer index = indexBySymbol.get(symbol);
      if (index == null) {
        throw new IllegalArgumentException(String.format("Unknown Huffman symbol: %d", symbol));
      }
      return lengths[index];
    }

    public int maximumLength() {
      return maximumLength;
    }

    public void writeSymbol(final BitOutputStream output, final int symbol) {
      final Integer index = indexBySymbol.get(symbol);
      if (index == null) {
        throw new IllegalArgumentException(String.format("Unknown Huffman symbol: %d", symbol));
      }
      final int length = lengths[index];
      final long code = codes[index];
      for (int bit = length - 1; bit >= 0; bit--) {
        output.writeBit(((code >>> bit) & 1L) != 0 ? Bit.TRUE : Bit.FALSE);
      }
    }

    public int readSymbol(final BitInputStream input) {
      Node node = root;
      while (!node.isLeaf()) {
        node = input.readBit().value() ? node.one : node.zero;
        if (node == null) {
          throw new IllegalArgumentException("Invalid canonical Huffman code in stream.");
        }
      }
      return node.symbol;
    }
  }

  public static Table build(final int[] symbols, final long[] weights, final int maximumCodeBits) {
    if (symbols == null
        || weights == null
        || symbols.length == 0
        || symbols.length != weights.length) {
      throw new IllegalArgumentException(
          "Huffman symbols and weights must be non-empty and equal.");
    }
    if (maximumCodeBits < 1 || maximumCodeBits > MAXIMUM_CODE_BITS) {
      throw new IllegalArgumentException("Invalid maximum Huffman code length.");
    }
    final Map<Integer, Integer> positionBySymbol = new HashMap<>();
    final PriorityQueue<TreeNode> queue =
        new PriorityQueue<>(
            Comparator.comparingLong((TreeNode node) -> node.weight)
                .thenComparingInt(node -> node.minimumSymbol));
    for (int index = 0; index < symbols.length; index++) {
      if (weights[index] <= 0) {
        throw new IllegalArgumentException("Huffman symbol weights must be positive.");
      }
      if (positionBySymbol.put(symbols[index], index) != null) {
        throw new IllegalArgumentException("Duplicate Huffman symbol: " + symbols[index]);
      }
      final Node leaf = new Node();
      leaf.symbol = symbols[index];
      queue.add(new TreeNode(weights[index], symbols[index], leaf, null, null));
    }
    while (queue.size() > 1) {
      final TreeNode zero = queue.poll();
      final TreeNode one = queue.poll();
      final Node parentNode = new Node();
      parentNode.zero = zero.node;
      parentNode.one = one.node;
      queue.add(
          new TreeNode(
              zero.weight + one.weight,
              Math.min(zero.minimumSymbol, one.minimumSymbol),
              parentNode,
              zero,
              one));
    }
    final int[] lengths = new int[symbols.length];
    assignLengths(queue.peek(), 0, lengths, positionBySymbol);
    for (final int length : lengths) {
      if (length < 1 || length > maximumCodeBits) {
        throw new IllegalArgumentException("Huffman code length out of range: " + length);
      }
    }
    final Integer[] order = new Integer[symbols.length];
    for (int index = 0; index < order.length; index++) order[index] = index;
    Arrays.sort(
        order,
        Comparator.comparingInt((Integer index) -> lengths[index])
            .thenComparingInt(index -> symbols[index]));
    final int[] sortedSymbols = new int[symbols.length];
    final int[] sortedLengths = new int[symbols.length];
    for (int position = 0; position < order.length; position++) {
      final int original = order[position];
      sortedSymbols[position] = symbols[original];
      sortedLengths[position] = lengths[original];
    }
    return buildFromLengths(sortedSymbols, sortedLengths, maximumCodeBits);
  }

  public static Table fromCodeLengths(final int[] symbols, final int[] lengths) {
    if (symbols == null
        || lengths == null
        || symbols.length == 0
        || symbols.length != lengths.length) {
      throw new IllegalArgumentException(
          "Huffman symbols and lengths must be non-empty and equal.");
    }
    final Integer[] order = new Integer[symbols.length];
    for (int index = 0; index < order.length; index++) order[index] = index;
    Arrays.sort(
        order,
        Comparator.comparingInt((Integer index) -> lengths[index])
            .thenComparingInt(index -> symbols[index]));
    final int[] sortedSymbols = new int[symbols.length];
    final int[] sortedLengths = new int[symbols.length];
    for (int position = 0; position < order.length; position++) {
      final int original = order[position];
      if (lengths[original] < 1 || lengths[original] > MAXIMUM_CODE_BITS) {
        throw new IllegalArgumentException("Invalid Huffman code length: " + lengths[original]);
      }
      sortedSymbols[position] = symbols[original];
      sortedLengths[position] = lengths[original];
    }
    return buildFromLengths(sortedSymbols, sortedLengths, MAXIMUM_CODE_BITS);
  }

  private static Table buildFromLengths(
      final int[] symbols, final int[] lengths, final int maximumCodeBits) {
    final long[] codes = new long[symbols.length];
    long nextCode = 0;
    int previousLength = 0;
    int maximumLength = 1;
    for (int index = 0; index < symbols.length; index++) {
      final int length = lengths[index];
      if (length < 1 || length > maximumCodeBits) {
        throw new IllegalArgumentException("Huffman code length out of range: " + length);
      }
      nextCode <<= length - previousLength;
      codes[index] = nextCode;
      if (length < MAXIMUM_CODE_BITS && nextCode >= (1L << length)) {
        throw new IllegalArgumentException("Canonical Huffman table overflows.");
      }
      nextCode++;
      previousLength = length;
      maximumLength = Math.max(maximumLength, length);
    }
    final Node root = new Node();
    for (int index = 0; index < symbols.length; index++) {
      Node node = root;
      final long code = codes[index];
      final int length = lengths[index];
      for (int bit = length - 1; bit >= 0; bit--) {
        final boolean one = ((code >>> bit) & 1L) != 0;
        if (node.isLeaf()) {
          throw new IllegalArgumentException("Huffman table has a prefix conflict.");
        }
        if (one) {
          if (node.one == null) node.one = new Node();
          node = node.one;
        } else {
          if (node.zero == null) node.zero = new Node();
          node = node.zero;
        }
      }
      if (node.isLeaf() || node.zero != null || node.one != null) {
        throw new IllegalArgumentException("Huffman table has duplicate codes.");
      }
      node.symbol = symbols[index];
    }
    return new Table(symbols, lengths, codes, root, maximumLength);
  }

  private static void assignLengths(
      final TreeNode node,
      final int depth,
      final int[] lengths,
      final Map<Integer, Integer> positionBySymbol) {
    if (node == null) return;
    if (node.node.isLeaf()) {
      final Integer position = positionBySymbol.get(node.node.symbol);
      if (position == null) throw new IllegalStateException("Missing Huffman symbol position.");
      lengths[position] = Math.max(1, depth);
      return;
    }
    assignLengths(node.zero, depth + 1, lengths, positionBySymbol);
    assignLengths(node.one, depth + 1, lengths, positionBySymbol);
  }
}

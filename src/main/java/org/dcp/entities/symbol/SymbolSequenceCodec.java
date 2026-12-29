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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import org.dcp.entities.codes.CanonicalHuffman;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Canonical Huffman codec for sequences of unique {@link Symbol} instances.
 *
 * <p>An {@link Iterable} of a single symbol type is accepted directly, so a DNA strand can be
 * compressed as {@code Iterable<DNASymbol>} without converting it to bytes first. Symbols are
 * identified by their symbol key and reconstructed with the supplied factory.
 */
public final class SymbolSequenceCodec<T extends Symbol> {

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

    final int[] symbolsByKey = new int[frequencies.size()];
    final long[] weights = new long[frequencies.size()];
    int index = 0;
    for (final Map.Entry<Integer, Long> frequency : frequencies.entrySet()) {
      symbolsByKey[index] = frequency.getKey();
      weights[index] = frequency.getValue();
      index++;
    }
    final CanonicalHuffman.Table table =
        CanonicalHuffman.build(symbolsByKey, weights, CanonicalHuffman.MAXIMUM_CODE_BITS);
    new UnsignedInteger(table.symbolCount(), BITS_IN_AN_INT).writeTo(output);
    for (int entry = 0; entry < table.symbolCount(); entry++) {
      new UnsignedInteger(table.symbolAt(entry) & 0xFFFFFFFFL, BITS_IN_AN_INT).writeTo(output);
      new UnsignedInteger(table.lengthAt(entry), BITS_IN_A_SHORT).writeTo(output);
    }
    for (final T symbol : symbols) {
      table.writeSymbol(output, symbolKey.applyAsInt(symbol));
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
    final int[] symbolsByKey = new int[alphabetSize];
    final int[] lengths = new int[alphabetSize];
    for (int entry = 0; entry < alphabetSize; entry++) {
      symbolsByKey[entry] = (int) new UnsignedInteger(BITS_IN_AN_INT).readFrom(input).value();
      lengths[entry] = (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(input).value();
    }
    final CanonicalHuffman.Table table = CanonicalHuffman.fromCodeLengths(symbolsByKey, lengths);
    for (int index = 0; index < symbolCount; index++) {
      final int key = table.readSymbol(input);
      final T symbol = symbolFactory.apply(key);
      if (symbol == null) {
        throw new IllegalArgumentException(
            String.format("Symbol factory returned null for key: %d", key));
      }
      result.add(symbol);
    }
    return result;
  }
}

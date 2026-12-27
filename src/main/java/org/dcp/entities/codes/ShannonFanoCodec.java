/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Shannon-Fano coding codec for byte arrays.
 *
 * <p>Symbols are ordered by descending frequency and recursively split into two groups with sums as
 * close to equal as possible. The serialized format is shared with {@link HuffmanCodec}: a 32-bit
 * symbol count, a prefix tree, and the coded symbols padded to a byte boundary.
 */
public final class ShannonFanoCodec implements BitStreamCodec<Integer> {

  public ShannonFanoCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ShannonFanoCodec length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] input = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    PrefixCodecSupport.encodePayload(bitOutputStream, input, buildTree(input));
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ShannonFanoCodec length hint must be non-negative.");
    }
    PrefixCodecSupport.decodePayload(bitInputStream, bitOutputStream, hint);
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new ShannonFanoCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new ShannonFanoCodec(), encoded);
  }

  private static final class SymbolFrequency {
    final int symbol;
    final long frequency;

    SymbolFrequency(final int symbol, final long frequency) {
      this.symbol = symbol;
      this.frequency = frequency;
    }
  }

  private static PrefixCodecSupport.Node buildTree(final byte[] input) {
    final long[] frequencies = new long[256];
    for (final byte symbol : input) {
      frequencies[symbol & 0xFF]++;
    }
    final List<SymbolFrequency> symbols = new ArrayList<>();
    for (int symbol = 0; symbol < 256; symbol++) {
      if (frequencies[symbol] > 0) {
        symbols.add(new SymbolFrequency(symbol, frequencies[symbol]));
      }
    }
    symbols.sort(
        (first, second) -> {
          final int frequencyCompare = Long.compare(second.frequency, first.frequency);
          if (frequencyCompare != 0) return frequencyCompare;
          return Integer.compare(first.symbol, second.symbol);
        });
    return buildSubtree(symbols, 0, symbols.size());
  }

  private static PrefixCodecSupport.Node buildSubtree(
      final List<SymbolFrequency> symbols, final int startIndex, final int endIndex) {
    if (endIndex - startIndex == 1) {
      final SymbolFrequency symbol = symbols.get(startIndex);
      return PrefixCodecSupport.Node.leaf(symbol.symbol, symbol.frequency);
    }
    long totalFrequency = 0;
    for (int index = startIndex; index < endIndex; index++) {
      totalFrequency += symbols.get(index).frequency;
    }
    long cumulativeFrequency = 0;
    long bestDifference = Long.MAX_VALUE;
    int bestSplit = startIndex + 1;
    for (int splitIndex = startIndex + 1; splitIndex < endIndex; splitIndex++) {
      cumulativeFrequency += symbols.get(splitIndex - 1).frequency;
      final long difference = Math.abs(totalFrequency - 2 * cumulativeFrequency);
      if (difference < bestDifference) {
        bestDifference = difference;
        bestSplit = splitIndex;
      }
    }
    final PrefixCodecSupport.Node left = buildSubtree(symbols, startIndex, bestSplit);
    final PrefixCodecSupport.Node right = buildSubtree(symbols, bestSplit, endIndex);
    return PrefixCodecSupport.Node.internal(left, right);
  }
}

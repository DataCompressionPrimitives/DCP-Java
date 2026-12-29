/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Simple symbol-adaptive canonical Huffman codec.
 *
 * <p>Both encoder and decoder start from uniform byte frequencies and rebuild the canonical code
 * after every symbol. No code table is transmitted; adaptation is deterministic on both sides.
 */
public final class AdaptiveHuffmanCodec implements BitStreamCodec<Integer> {

  private static final int SYMBOL_COUNT = 256;

  public AdaptiveHuffmanCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream output, final BitInputStream input, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Adaptive Huffman length hint must be non-negative.");
    }
    final long[] weights = initialWeights();
    final int[] symbols = symbols();
    for (int index = 0; index < hint; index++) {
      final int symbol = input.readByte() & 0xFF;
      final CanonicalHuffman.Table table =
          CanonicalHuffman.build(symbols, weights, CanonicalHuffman.MAXIMUM_CODE_BITS);
      table.writeSymbol(output, symbol);
      weights[symbol]++;
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Adaptive Huffman length hint must be non-negative.");
    }
    final long[] weights = initialWeights();
    final int[] symbols = symbols();
    for (int index = 0; index < hint; index++) {
      final CanonicalHuffman.Table table =
          CanonicalHuffman.build(symbols, weights, CanonicalHuffman.MAXIMUM_CODE_BITS);
      final int symbol = table.readSymbol(input);
      output.writeByte(symbol);
      weights[symbol]++;
    }
  }

  private static long[] initialWeights() {
    final long[] weights = new long[SYMBOL_COUNT];
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) weights[symbol] = 1L;
    return weights;
  }

  private static int[] symbols() {
    final int[] symbols = new int[SYMBOL_COUNT];
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) symbols[symbol] = symbol;
    return symbols;
  }
}

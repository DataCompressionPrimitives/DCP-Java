/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Explicit canonical Huffman codec for byte streams.
 *
 * <p>The payload stores only the alphabet's symbols and canonical code lengths, followed by the
 * coded bit sequence. This is a compact alternative to the tree-serialized {@link HuffmanCodec}.
 */
public final class CanonicalHuffmanCodec implements BufferingBitStreamCodec<Long> {

  public CanonicalHuffmanCodec() {}

  @Override
  public void encodeTo(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final int length = BitStreamCodecSupport.checkedIntLength(hint, "Canonical Huffman");
    if (length == 0) return;
    final byte[] bytes = new byte[length];
    input.readBytes(bytes, 0, length);
    final long[] frequencies = new long[256];
    for (final byte value : bytes) frequencies[value & 0xFF]++;
    final int[] symbols = new int[256];
    final long[] weights = new long[256];
    int count = 0;
    for (int symbol = 0; symbol < 256; symbol++) {
      if (frequencies[symbol] > 0) {
        symbols[count] = symbol;
        weights[count] = frequencies[symbol];
        count++;
      }
    }
    final CanonicalHuffman.Table table =
        CanonicalHuffman.build(
            java.util.Arrays.copyOf(symbols, count),
            java.util.Arrays.copyOf(weights, count),
            CanonicalHuffman.MAXIMUM_CODE_BITS);
    new UnsignedInteger(table.symbolCount(), 32).writeTo(output);
    for (int entry = 0; entry < table.symbolCount(); entry++) {
      new UnsignedInteger(table.symbolAt(entry), 8).writeTo(output);
      new UnsignedInteger(table.lengthAt(entry), 16).writeTo(output);
    }
    for (final byte value : bytes) {
      table.writeSymbol(output, value & 0xFF);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Long hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Canonical Huffman length hint must be non-negative.");
    }
    if (hint == 0) return;
    final long symbolCountLong = new UnsignedInteger(32).readFrom(input).value();
    if (symbolCountLong < 1 || symbolCountLong > 256) {
      throw new IllegalArgumentException(
          String.format("Canonical Huffman symbol count out of range: %d", symbolCountLong));
    }
    final int symbolCount = (int) symbolCountLong;
    final int[] symbols = new int[symbolCount];
    final int[] lengths = new int[symbolCount];
    for (int index = 0; index < symbolCount; index++) {
      symbols[index] = (int) new UnsignedInteger(8).readFrom(input).value();
      lengths[index] = (int) new UnsignedInteger(16).readFrom(input).value();
    }
    final CanonicalHuffman.Table table = CanonicalHuffman.fromCodeLengths(symbols, lengths);
    for (long index = 0; index < hint; index++) {
      output.writeByte(table.readSymbol(input));
    }
  }
}

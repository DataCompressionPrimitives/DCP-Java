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

import java.util.PriorityQueue;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Huffman coding codec for byte arrays.
 *
 * <p>Encoded bytes contain a 32-bit symbol count, a serialized prefix tree, and the Huffman coded
 * symbols padded to a byte boundary.
 */
public final class HuffmanCodec implements BitStreamCodec<Integer> {

  public HuffmanCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("HuffmanCodec length hint must be non-negative.");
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
      throw new IllegalArgumentException("HuffmanCodec length hint must be non-negative.");
    }
    PrefixCodecSupport.decodePayload(bitInputStream, bitOutputStream, hint);
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new HuffmanCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new HuffmanCodec(), encoded);
  }

  private static PrefixCodecSupport.Node buildTree(final byte[] input) {
    final long[] frequencies = new long[256];
    for (final byte symbol : input) {
      frequencies[symbol & 0xFF]++;
    }
    final PriorityQueue<PrefixCodecSupport.Node> queue =
        new PriorityQueue<>(
            (first, second) -> {
              final int weightCompare = Long.compare(first.weight, second.weight);
              if (weightCompare != 0) return weightCompare;
              return Integer.compare(first.minSymbol, second.minSymbol);
            });
    for (int symbol = 0; symbol < 256; symbol++) {
      if (frequencies[symbol] > 0) {
        queue.add(PrefixCodecSupport.Node.leaf(symbol, frequencies[symbol]));
      }
    }
    while (queue.size() > 1) {
      final PrefixCodecSupport.Node first = queue.poll();
      final PrefixCodecSupport.Node second = queue.poll();
      queue.add(PrefixCodecSupport.Node.internal(first, second));
    }
    return queue.poll();
  }
}

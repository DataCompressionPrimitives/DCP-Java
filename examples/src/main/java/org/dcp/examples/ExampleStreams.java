/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import java.io.ByteArrayOutputStream;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.dcp.util.ZigZagUtil;

/** Small shared in-memory adapter used by examples; format-specific examples stay byte oriented. */
public final class ExampleStreams {

  private ExampleStreams() {}

  public static byte[] encode(final BitStreamCodec<Integer> codec, final byte[] input) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    codec.encodeTo(output, new ByteArrayBitInputStream(input), input.length);
    output.flushBits();
    return output.toByteArray();
  }

  public static byte[] decode(
      final BitStreamCodec<Integer> codec, final byte[] encoded, final int length) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    final BitInputStream input = new ByteArrayBitInputStream(encoded);
    codec.decodeFrom(input, output, length);
    output.flushBits();
    return output.toByteArray();
  }

  public static byte[] toVarints(final int[] values) {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    for (final int value : values) {
      int zigzag = ZigZagUtil.zigzagEncode(value);
      while ((zigzag & ~0x7F) != 0) {
        output.write((zigzag & 0x7F) | 0x80);
        zigzag >>>= 7;
      }
      output.write(zigzag & 0x7F);
    }
    return output.toByteArray();
  }

  public static int[] fromVarints(final byte[] data, final int count) {
    final int[] values = new int[count];
    int position = 0;
    for (int index = 0; index < count; index++) {
      int zigzag = 0;
      int shift = 0;
      while (true) {
        if (position >= data.length) {
          throw new IllegalArgumentException("Truncated varint stream.");
        }
        final int current = data[position++] & 0xFF;
        zigzag |= (current & 0x7F) << shift;
        if ((current & 0x80) == 0) break;
        shift += 7;
        if (shift > 35) throw new IllegalArgumentException("Varint too long.");
      }
      values[index] = ZigZagUtil.zigzagDecode(zigzag);
    }
    return values;
  }

  public static void writeVarint(final ByteArrayOutputStream output, final int value) {
    int zigzag = ZigZagUtil.zigzagEncode(value);
    while ((zigzag & ~0x7F) != 0) {
      output.write((zigzag & 0x7F) | 0x80);
      zigzag >>>= 7;
    }
    output.write(zigzag & 0x7F);
  }

  public static int readVarint(final byte[] data, final int[] position) {
    int zigzag = 0;
    int shift = 0;
    while (true) {
      if (position[0] >= data.length) {
        throw new IllegalArgumentException("Truncated varint stream.");
      }
      final int current = data[position[0]++] & 0xFF;
      zigzag |= (current & 0x7F) << shift;
      if ((current & 0x80) == 0) break;
      shift += 7;
      if (shift > 35) throw new IllegalArgumentException("Varint too long.");
    }
    return ZigZagUtil.zigzagDecode(zigzag);
  }
}

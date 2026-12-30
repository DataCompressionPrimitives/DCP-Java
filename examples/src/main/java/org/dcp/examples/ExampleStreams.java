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
import org.dcp.entities.primitives.Base128Varint;
import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Small shared in-memory adapter used by examples; format-specific examples stay byte oriented. */
public final class ExampleStreams {

  private static final int MAXIMUM_INT_VARINT_BYTES = 5;

  private ExampleStreams() {}

  public static byte[] encode(final BitStreamCodec<Long> codec, final byte[] input) {
    return encode(codec, Long.valueOf(input.length), input);
  }

  public static <H> byte[] encode(final BitStreamCodec<H> codec, final H hint, final byte[] input) {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.encodeTo(output, new ByteArrayBitInputStream(input), hint);
      return output.toByteArray();
    }
  }

  public static byte[] decode(
      final BitStreamCodec<Long> codec, final byte[] encoded, final long length) {
    return decode(codec, Long.valueOf(length), encoded);
  }

  public static <H> byte[] decode(
      final BitStreamCodec<H> codec, final H hint, final byte[] encoded) {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      final BitInputStream input = new ByteArrayBitInputStream(encoded);
      codec.decodeFrom(input, output, hint);
      return output.toByteArray();
    }
  }

  public static byte[] toVarints(final int[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      for (final int value : values) {
        Base128Varint.writeSigned(output, value);
      }
      return output.toByteArray();
    }
  }

  public static int[] fromVarints(final byte[] data, final int count) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (count < 0) throw new IllegalArgumentException("Count must be non-negative.");
    final int[] values = new int[count];
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(data);
    for (int index = 0; index < count; index++) {
      values[index] = readIntVarint(input);
    }
    return values;
  }

  public static void writeVarint(final ByteArrayOutputStream output, final int value) {
    if (output == null) throw new IllegalArgumentException("Output must not be null.");
    final byte[] encoded;
    try (ByteArrayBitOutputStream encodedOutput = new ByteArrayBitOutputStream()) {
      Base128Varint.writeSigned(encodedOutput, value);
      encoded = encodedOutput.toByteArray();
    }
    output.write(encoded, 0, encoded.length);
  }

  public static int readVarint(final byte[] data, final int[] position) {
    if (data == null || position == null || position.length == 0) {
      throw new IllegalArgumentException("Data and position must not be null.");
    }
    if (position[0] < 0 || position[0] >= data.length) {
      throw new IllegalArgumentException("Truncated varint stream.");
    }
    final int start = position[0];
    final ByteArrayBitInputStream input =
        new ByteArrayBitInputStream(data, start, data.length - start);
    final int value = readIntVarint(input);
    position[0] = start + (int) input.metrics().bytesRead();
    return value;
  }

  private static int readIntVarint(final ByteArrayBitInputStream input) {
    final long beforeBytes = input.metrics().bytesRead();
    final long decoded;
    try {
      decoded = Base128Varint.readSigned(input);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException("Truncated varint stream.", exception);
    }
    if (input.metrics().bytesRead() - beforeBytes > MAXIMUM_INT_VARINT_BYTES) {
      throw new IllegalArgumentException("Varint too long.");
    }
    if (decoded < Integer.MIN_VALUE || decoded > Integer.MAX_VALUE) {
      throw new IllegalArgumentException("Varint value is out of int range.");
    }
    return (int) decoded;
  }
}

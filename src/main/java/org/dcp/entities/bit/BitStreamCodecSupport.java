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
package org.dcp.entities.bit;

import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.Integer;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Stream helpers built on {@link BitStreamSerializable} primitives.
 *
 * <p>Preferred over ad-hoc bit shifting helpers: values are read and written by the serializable
 * primitives so all codecs share the same bit conventions and bounds checks.
 */
public final class BitStreamCodecSupport {

  private BitStreamCodecSupport() {}

  public static void writeUnsigned(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    if (sizeInBits <= 63) {
      new UnsignedInteger(value, sizeInBits).writeTo(bitOutputStream);
    } else {
      new BigUnsignedInteger(java.math.BigInteger.valueOf(value), sizeInBits)
          .writeTo(bitOutputStream);
    }
  }

  public static long readUnsigned(final BitInputStream bitInputStream, final int sizeInBits) {
    if (sizeInBits <= 63) {
      return new UnsignedInteger(sizeInBits).readFrom(bitInputStream).value();
    }
    return new BigUnsignedInteger(sizeInBits).readFrom(bitInputStream).value().longValue();
  }

  public static void writeSigned(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    new Integer(value, sizeInBits).writeTo(bitOutputStream);
  }

  public static long readSigned(final BitInputStream bitInputStream, final int sizeInBits) {
    return new Integer(sizeInBits).readFrom(bitInputStream).value();
  }

  public static byte[] readBytes(final BitInputStream bitInputStream, final int count) {
    if (count < 0) {
      throw new IllegalArgumentException(String.format("Negative byte count: %d", count));
    }
    final byte[] bytes = new byte[count];
    bitInputStream.readBytes(bytes, 0, count);
    return bytes;
  }

  public static void writeBytes(final BitOutputStream bitOutputStream, final byte[] bytes) {
    bitOutputStream.writeBytes(bytes, 0, bytes.length);
  }

  /**
   * Legacy byte-array adapter: writes a 32-bit length header followed by the streaming codec
   * payload.
   */
  public static byte[] encodeWithLengthHeader(
      final BitStreamCodec<java.lang.Integer> codec, final byte[] input) {
    if (codec == null || input == null) {
      throw new IllegalArgumentException("Codec and input must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new UnsignedInteger(input.length, 32).writeTo(output);
    codec.encodeTo(output, new ByteArrayBitInputStream(input), input.length);
    return output.toByteArray();
  }

  /** Legacy byte-array adapter for codecs whose payload has no leading length header. */
  public static byte[] encodeRaw(
      final BitStreamCodec<java.lang.Integer> codec, final byte[] input) {
    if (codec == null || input == null) {
      throw new IllegalArgumentException("Codec and input must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    codec.encodeTo(output, new ByteArrayBitInputStream(input), input.length);
    return output.toByteArray();
  }

  /** Legacy byte-array adapter for codecs whose payload decodes without a length hint. */
  public static byte[] decodeRaw(
      final BitStreamCodec<java.lang.Integer> codec, final byte[] encoded) {
    if (codec == null || encoded == null) {
      throw new IllegalArgumentException("Codec and encoded data must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.decodeFrom(new ByteArrayBitInputStream(encoded), output, null);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    return output.toByteArray();
  }

  /** Legacy byte-array adapter: reads the 32-bit length header and runs the streaming codec. */
  public static byte[] decodeWithLengthHeader(
      final BitStreamCodec<java.lang.Integer> codec, final byte[] encoded) {
    if (codec == null || encoded == null) {
      throw new IllegalArgumentException("Codec and encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final long length = new UnsignedInteger(32).readFrom(input).value();
    if (length < 0 || length > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.decodeFrom(input, output, (int) length);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    return output.toByteArray();
  }
}

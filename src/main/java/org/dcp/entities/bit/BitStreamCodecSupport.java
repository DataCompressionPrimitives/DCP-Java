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
    for (int index = 0; index < count; index++) {
      bytes[index] = (byte) readUnsigned(bitInputStream, 8);
    }
    return bytes;
  }

  public static void writeBytes(final BitOutputStream bitOutputStream, final byte[] bytes) {
    for (final byte value : bytes) {
      writeUnsigned(bitOutputStream, value & 0xFF, 8);
    }
  }
}

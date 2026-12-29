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
import org.dcp.entities.primitives.Decimal;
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
    bitInputStream.readBytes(bytes, 0, count);
    return bytes;
  }

  public static void writeInt(final BitOutputStream bitOutputStream, final int value) {
    writeSigned(bitOutputStream, value, 32);
  }

  public static int readInt(final BitInputStream bitInputStream) {
    return (int) readSigned(bitInputStream, 32);
  }

  public static void writeDouble(final BitOutputStream bitOutputStream, final double value) {
    new Decimal(value).writeTo(bitOutputStream);
  }

  public static double readDouble(final BitInputStream bitInputStream) {
    return new Decimal().readFrom(bitInputStream).doubleValue();
  }

  public static void writeDoubles(final BitOutputStream bitOutputStream, final double[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    writeInt(bitOutputStream, values.length);
    for (final double value : values) {
      writeDouble(bitOutputStream, value);
    }
  }

  public static double[] readDoubles(final BitInputStream bitInputStream) {
    final int count = readInt(bitInputStream);
    if (count < 0) {
      throw new IllegalArgumentException(String.format("Negative value count: %d", count));
    }
    final double[] values = new double[count];
    for (int index = 0; index < count; index++) {
      values[index] = readDouble(bitInputStream);
    }
    return values;
  }

  public static void writeBytes(final BitOutputStream bitOutputStream, final byte[] bytes) {
    bitOutputStream.writeBytes(bytes, 0, bytes.length);
  }
}

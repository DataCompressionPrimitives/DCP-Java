/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.bit;

import org.dcp.entities.Constants;
import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.Integer;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Stream helpers built on {@link BitStreamSerializable} primitives.
 *
 * <p>Preferred over ad-hoc bit shifting helpers: values are read and written by the serializable
 * primitives so all codecs share the same bit conventions and bounds checks. This class also owns
 * framed and multi-value fixed-width packing helpers; {@link BitUtil} remains limited to
 * single-field operations.
 */
public final class BitStreamCodecSupport {

  private BitStreamCodecSupport() {}

  public static void writeUnsigned(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    if (sizeInBits <= Constants.BITS_IN_A_LONG - 1) {
      new UnsignedInteger(value, sizeInBits).writeTo(bitOutputStream);
    } else if (sizeInBits == Constants.BITS_IN_A_LONG) {
      BitUtil.writeUnsignedLong(bitOutputStream, value, sizeInBits);
    } else {
      new BigUnsignedInteger(java.math.BigInteger.valueOf(value), sizeInBits)
          .writeTo(bitOutputStream);
    }
  }

  public static long readUnsigned(final BitInputStream bitInputStream, final int sizeInBits) {
    if (sizeInBits <= Constants.BITS_IN_A_LONG - 1) {
      return new UnsignedInteger(sizeInBits).readFrom(bitInputStream).value();
    }
    if (sizeInBits == Constants.BITS_IN_A_LONG) {
      return BitUtil.readUnsignedLong(bitInputStream, sizeInBits);
    }
    return new BigUnsignedInteger(sizeInBits).readFrom(bitInputStream).value().longValue();
  }

  public static void writeFixedWidth(
      final BitOutputStream bitOutputStream, final long value, final int width) {
    validateFixedWidth(width);
    BitUtil.writeUnsignedLong(bitOutputStream, value, width);
  }

  public static long readFixedWidth(final BitInputStream bitInputStream, final int width) {
    validateFixedWidth(width);
    return BitUtil.readUnsignedLong(bitInputStream, width);
  }

  public static void writeFixedWidth(
      final BitOutputStream bitOutputStream, final long[] values, final int width) {
    if (values == null) {
      throw new IllegalArgumentException("Values must not be null.");
    }
    writeFixedWidth(bitOutputStream, values, 0, values.length, width);
  }

  public static void writeFixedWidth(
      final BitOutputStream bitOutputStream,
      final long[] values,
      final int offset,
      final int count,
      final int width) {
    if (bitOutputStream == null) {
      throw new IllegalArgumentException("BitOutputStream must not be null.");
    }
    validateFixedWidth(width);
    validateRange(values, offset, count);
    for (int index = 0; index < count; index++) {
      BitUtil.writeUnsignedLong(bitOutputStream, values[offset + index], width);
    }
  }

  public static long[] readFixedWidth(
      final BitInputStream bitInputStream, final int count, final int width) {
    if (count < 0) {
      throw new IllegalArgumentException(String.format("Negative value count: %d", count));
    }
    final long[] values = new long[count];
    readFixedWidth(bitInputStream, values, 0, count, width);
    return values;
  }

  public static void readFixedWidth(
      final BitInputStream bitInputStream, final long[] values, final int width) {
    if (values == null) {
      throw new IllegalArgumentException("Values must not be null.");
    }
    readFixedWidth(bitInputStream, values, 0, values.length, width);
  }

  public static void readFixedWidth(
      final BitInputStream bitInputStream,
      final long[] values,
      final int offset,
      final int count,
      final int width) {
    if (bitInputStream == null) {
      throw new IllegalArgumentException("BitInputStream must not be null.");
    }
    validateFixedWidth(width);
    validateRange(values, offset, count);
    for (int index = 0; index < count; index++) {
      values[offset + index] = BitUtil.readUnsignedLong(bitInputStream, width);
    }
  }

  public static void writeSigned(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    new Integer(value, sizeInBits).writeTo(bitOutputStream);
  }

  public static long readSigned(final BitInputStream bitInputStream, final int sizeInBits) {
    return new Integer(sizeInBits).readFrom(bitInputStream).value();
  }

  public static int checkedIntLength(final Long hint, final String codecName) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException(codecName + " length hint must be non-negative.");
    }
    if (hint > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          codecName + " length hint exceeds " + java.lang.Integer.MAX_VALUE + ". Value: " + hint);
    }
    return hint.intValue();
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
    writeSigned(bitOutputStream, value, Constants.BITS_IN_AN_INT);
  }

  public static int readInt(final BitInputStream bitInputStream) {
    return (int) readSigned(bitInputStream, Constants.BITS_IN_AN_INT);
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

  public static void writeLittleEndian(
      final BitOutputStream bitOutputStream, final long value, final int byteCount) {
    if (bitOutputStream == null) {
      throw new IllegalArgumentException("BitOutputStream must not be null.");
    }
    validateByteCount(byteCount);
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      bitOutputStream.writeByte((int) ((value >>> (Constants.BITS_IN_A_BYTE * byteIter)) & 0xFF));
    }
  }

  public static long readLittleEndian(final BitInputStream bitInputStream, final int byteCount) {
    if (bitInputStream == null) {
      throw new IllegalArgumentException("BitInputStream must not be null.");
    }
    validateByteCount(byteCount);
    long value = 0L;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (bitInputStream.readByte() & 0xFF) << (Constants.BITS_IN_A_BYTE * byteIter);
    }
    return value;
  }

  private static void validateByteCount(final int byteCount) {
    if (byteCount < 0 || byteCount > Constants.BYTES_IN_A_LONG) {
      throw new IllegalArgumentException(
          String.format(
              "Byte count must be in range 0-%d. Byte count: %d",
              Constants.BYTES_IN_A_LONG, byteCount));
    }
  }

  private static void validateFixedWidth(final int width) {
    if (width < 0 || width > Constants.BITS_IN_A_LONG) {
      throw new IllegalArgumentException(
          String.format(
              "Fixed width must be in range 0-%d. Width: %d", Constants.BITS_IN_A_LONG, width));
    }
  }

  private static void validateRange(final long[] values, final int offset, final int count) {
    if (values == null) {
      throw new IllegalArgumentException("Values must not be null.");
    }
    if (offset < 0 || count < 0 || offset > values.length - count) {
      throw new IllegalArgumentException(
          String.format(
              "Invalid range. Offset: %d, count: %d, length: %d", offset, count, values.length));
    }
  }
}

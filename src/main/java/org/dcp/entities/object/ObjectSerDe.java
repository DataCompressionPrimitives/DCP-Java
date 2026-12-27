/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.object;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Self-describing SerDe for common simple Java object types. */
public final class ObjectSerDe {

  private static final int TAG_NULL = 0;
  private static final int TAG_BOOLEAN = 1;
  private static final int TAG_INTEGER = 2;
  private static final int TAG_LONG = 3;
  private static final int TAG_DOUBLE = 4;
  private static final int TAG_STRING = 5;
  private static final int TAG_BYTES = 6;

  private ObjectSerDe() {}

  public static byte[] encode(final Object value) {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    encodeValue(output, value);
    return output.toByteArray();
  }

  private static void encodeValue(final ByteArrayOutputStream output, final Object value) {
    if (value == null) {
      output.write(TAG_NULL);
    } else if (value instanceof Boolean) {
      output.write(TAG_BOOLEAN);
      output.write(((Boolean) value).booleanValue() ? 1 : 0);
    } else if (value instanceof Integer) {
      output.write(TAG_INTEGER);
      writeLittleEndian(output, ((Integer) value).longValue(), 4);
    } else if (value instanceof Long) {
      output.write(TAG_LONG);
      writeLittleEndian(output, ((Long) value).longValue(), 8);
    } else if (value instanceof Double) {
      output.write(TAG_DOUBLE);
      writeLittleEndian(output, Double.doubleToRawLongBits((Double) value), 8);
    } else if (value instanceof String) {
      output.write(TAG_STRING);
      final byte[] bytes = ((String) value).getBytes(StandardCharsets.UTF_8);
      writeLittleEndian(output, bytes.length, 4);
      output.write(bytes, 0, bytes.length);
    } else if (value instanceof byte[]) {
      output.write(TAG_BYTES);
      final byte[] bytes = (byte[]) value;
      writeLittleEndian(output, bytes.length, 4);
      output.write(bytes, 0, bytes.length);
    } else {
      throw new IllegalArgumentException(
          String.format("Unsupported object type: %s", value.getClass().getName()));
    }
  }

  public static Object decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final int[] position = {0};
    final Object value = decodeValue(encoded, position);
    if (position[0] != encoded.length) {
      throw new IllegalArgumentException("Trailing bytes in encoded object.");
    }
    return value;
  }

  private static Object decodeValue(final byte[] encoded, final int[] position) {
    if (position[0] >= encoded.length) {
      throw new IllegalArgumentException("Encoded object truncated before tag.");
    }
    final int tag = encoded[position[0]++] & 0xFF;
    if (tag == TAG_NULL) {
      return null;
    }
    if (tag == TAG_BOOLEAN) {
      ensureAvailable(encoded, position, 1);
      final int value = encoded[position[0]++] & 0xFF;
      if (value != 0 && value != 1) {
        throw new IllegalArgumentException("Invalid boolean value.");
      }
      return Boolean.valueOf(value == 1);
    }
    if (tag == TAG_INTEGER) {
      ensureAvailable(encoded, position, 4);
      final long value = readLittleEndian(encoded, position, 4);
      return Integer.valueOf((int) value);
    }
    if (tag == TAG_LONG) {
      ensureAvailable(encoded, position, 8);
      return Long.valueOf(readLittleEndian(encoded, position, 8));
    }
    if (tag == TAG_DOUBLE) {
      ensureAvailable(encoded, position, 8);
      return Double.valueOf(Double.longBitsToDouble(readLittleEndian(encoded, position, 8)));
    }
    if (tag == TAG_STRING || tag == TAG_BYTES) {
      ensureAvailable(encoded, position, 4);
      final long lengthLong = readLittleEndian(encoded, position, 4);
      if (lengthLong < 0 || lengthLong > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(String.format("Length out of range: %d", lengthLong));
      }
      final int length = (int) lengthLong;
      ensureAvailable(encoded, position, length);
      final byte[] bytes = Arrays.copyOfRange(encoded, position[0], position[0] + length);
      position[0] += length;
      if (tag == TAG_STRING) {
        return new String(bytes, StandardCharsets.UTF_8);
      }
      return bytes;
    }
    throw new IllegalArgumentException(String.format("Unknown object tag: %d", tag));
  }

  private static void ensureAvailable(final byte[] encoded, final int[] position, final int count) {
    if (count < 0 || position[0] + count > encoded.length) {
      throw new IllegalArgumentException("Encoded object truncated.");
    }
  }

  private static void writeLittleEndian(
      final ByteArrayOutputStream output, final long value, final int byteCount) {
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      output.write((int) ((value >>> (8 * byteIter)) & 0xFF));
    }
  }

  private static long readLittleEndian(
      final byte[] data, final int[] position, final int byteCount) {
    long value = 0;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (data[position[0]++] & 0xFF) << (8 * byteIter);
    }
    return value;
  }
}

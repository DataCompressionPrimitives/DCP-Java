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
package org.dcp.entities.object;

import static org.dcp.entities.Constants.BITS_IN_AN_INT;
import static org.dcp.entities.Constants.BITS_IN_A_BYTE;
import static org.dcp.entities.Constants.BITS_IN_A_LONG;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Self-describing SerDe for common simple Java object types using bit-stream primitives. */
public final class ObjectSerDe {

  private static final int TAG_NULL = 0;
  private static final int TAG_BOOLEAN = 1;
  private static final int TAG_INTEGER = 2;
  private static final int TAG_LONG = 3;
  private static final int TAG_DOUBLE = 4;
  private static final int TAG_STRING = 5;
  private static final int TAG_BYTES = 6;
  private static final int LONG_VALUE_BITS = BITS_IN_A_LONG + 1;

  private ObjectSerDe() {}

  public static byte[] encode(final Object value) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    final BitOutputStream bitOutputStream = output;
    try {
      encodeValue(bitOutputStream, value);
      bitOutputStream.flushBits();
      return output.toByteArray();
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException("Unable to encode object.", exception);
    }
  }

  private static void encodeValue(final BitOutputStream bitOutputStream, final Object value) {
    if (value == null) {
      new UnsignedInteger(TAG_NULL, BITS_IN_A_BYTE).writeTo(bitOutputStream);
    } else if (value instanceof Boolean) {
      new UnsignedInteger(TAG_BOOLEAN, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      new org.dcp.entities.primitives.Boolean((Boolean) value).writeTo(bitOutputStream);
    } else if (value instanceof Integer) {
      new UnsignedInteger(TAG_INTEGER, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      new org.dcp.entities.primitives.Integer(((Integer) value).longValue(), BITS_IN_AN_INT + 1)
          .writeTo(bitOutputStream);
    } else if (value instanceof Long) {
      new UnsignedInteger(TAG_LONG, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      new org.dcp.entities.primitives.BigInteger(
              java.math.BigInteger.valueOf((Long) value), LONG_VALUE_BITS)
          .writeTo(bitOutputStream);
    } else if (value instanceof Double) {
      new UnsignedInteger(TAG_DOUBLE, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      new Decimal((Double) value).writeTo(bitOutputStream);
    } else if (value instanceof String) {
      new UnsignedInteger(TAG_STRING, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      final byte[] bytes = ((String) value).getBytes(StandardCharsets.UTF_8);
      new UnsignedInteger(bytes.length, BITS_IN_AN_INT).writeTo(bitOutputStream);
      BitStreamCodecSupport.writeBytes(bitOutputStream, bytes);
    } else if (value instanceof byte[]) {
      new UnsignedInteger(TAG_BYTES, BITS_IN_A_BYTE).writeTo(bitOutputStream);
      final byte[] bytes = (byte[]) value;
      new UnsignedInteger(bytes.length, BITS_IN_AN_INT).writeTo(bitOutputStream);
      BitStreamCodecSupport.writeBytes(bitOutputStream, bytes);
    } else {
      throw new IllegalArgumentException(
          String.format("Unsupported object type: %s", value.getClass().getName()));
    }
  }

  public static Object decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final BitInputStream bitInputStream = new ByteArrayBitInputStream(encoded);
    try {
      return decodeValue(bitInputStream, encoded.length);
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException("Encoded object truncated.", exception);
    }
  }

  private static Object decodeValue(final BitInputStream bitInputStream, final int encodedLength) {
    final int tag = (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
    if (tag == TAG_NULL) {
      return null;
    }
    if (tag == TAG_BOOLEAN) {
      return java.lang.Boolean.valueOf(
          new org.dcp.entities.primitives.Boolean().readFrom(bitInputStream).value());
    }
    if (tag == TAG_INTEGER) {
      return java.lang.Integer.valueOf(
          (int)
              new org.dcp.entities.primitives.Integer(BITS_IN_AN_INT + 1)
                  .readFrom(bitInputStream)
                  .value());
    }
    if (tag == TAG_LONG) {
      return java.lang.Long.valueOf(
          new org.dcp.entities.primitives.BigInteger(LONG_VALUE_BITS)
              .readFrom(bitInputStream)
              .value()
              .longValueExact());
    }
    if (tag == TAG_DOUBLE) {
      return java.lang.Double.valueOf(new Decimal().readFrom(bitInputStream).doubleValue());
    }
    if (tag == TAG_STRING || tag == TAG_BYTES) {
      final long lengthLong = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
      if (lengthLong < 0 || lengthLong > encodedLength) {
        throw new IllegalArgumentException(String.format("Length out of range: %d", lengthLong));
      }
      final byte[] bytes = BitStreamCodecSupport.readBytes(bitInputStream, (int) lengthLong);
      if (tag == TAG_STRING) {
        return new String(bytes, StandardCharsets.UTF_8);
      }
      return bytes;
    }
    throw new IllegalArgumentException(String.format("Unknown object tag: %d", tag));
  }
}

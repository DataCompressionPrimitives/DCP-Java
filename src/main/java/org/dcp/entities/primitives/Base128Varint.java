/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.primitives;

import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.ZigZagUtil;

/** Protobuf/Thrift-style base-128 varint (7 data bits per byte, LSB group first). */
public final class Base128Varint implements BitStreamSerializable<Base128Varint> {

  private final long value;
  private final boolean signed;

  private Base128Varint(final long value, final boolean signed) {
    this.value = value;
    this.signed = signed;
  }

  public static void writeUnsigned(final BitOutputStream output, final long value) {
    if (output == null) throw new IllegalArgumentException("BitOutputStream must not be null.");
    long remaining = value;
    while ((remaining & ~0x7FL) != 0L) {
      output.writeByte((int) ((remaining & 0x7FL) | 0x80L));
      remaining >>>= 7;
    }
    output.writeByte((int) remaining);
  }

  public static long readUnsigned(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("BitInputStream must not be null.");
    long result = 0L;
    int shift = 0;
    while (shift <= 63) {
      final int current = input.readByte() & 0xFF;
      if (shift == 63) {
        if ((current & 0x7E) != 0) {
          throw new IllegalArgumentException("Base-128 varint overflows 64 bits.");
        }
        result |= (long) (current & 1) << 63;
      } else {
        result |= (long) (current & 0x7F) << shift;
      }
      if ((current & 0x80) == 0) return result;
      shift += 7;
    }
    throw new IllegalArgumentException("Base-128 varint is too long.");
  }

  public static void writeSigned(final BitOutputStream output, final long value) {
    writeUnsigned(output, ZigZagUtil.zigzagEncode(value));
  }

  public static long readSigned(final BitInputStream input) {
    return ZigZagUtil.zigzagDecode(readUnsigned(input));
  }

  public static Base128Varint ofUnsigned(final long value) {
    return new Base128Varint(value, false);
  }

  public static Base128Varint ofSigned(final long value) {
    return new Base128Varint(value, true);
  }

  public long value() {
    return value;
  }

  public boolean isSigned() {
    return signed;
  }

  @Override
  public Base128Varint readFrom(final BitInputStream input) {
    return new Base128Varint(signed ? readSigned(input) : readUnsigned(input), signed);
  }

  @Override
  public void writeTo(final BitOutputStream output) {
    if (signed) {
      writeSigned(output, value);
    } else {
      writeUnsigned(output, value);
    }
  }
}

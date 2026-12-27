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
package org.dcp.entities.primitives;

import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Comma coded non-negative integer using fixed {@code chunkSizeInBits}-bit chunks.
 *
 * <p>The all-ones chunk is the comma terminator. Digits are written in base {@code 2^k - 1}. Zero
 * is encoded as the comma alone. A 1-bit comma degenerates to unary coding with zeros followed by a
 * terminating one.
 */
public class CommaInteger implements BitStreamSerializable<CommaInteger> {

  private final long integralValue;
  private final int chunkSizeInBits;

  public CommaInteger(final long integralValue, final int chunkSizeInBits) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (chunkSizeInBits < 1 || chunkSizeInBits > 63) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be in range 1-63. ChunkSize: %d", chunkSizeInBits));
    }
    this.integralValue = integralValue;
    this.chunkSizeInBits = chunkSizeInBits;
  }

  public CommaInteger(final long integralValue) {
    this(integralValue, 2);
  }

  public CommaInteger() {
    this(0, 2);
  }

  private long commaValue() {
    return (1L << chunkSizeInBits) - 1;
  }

  private long baseValue() {
    return commaValue();
  }

  private int numberOfDigits(final long value) {
    final long base = baseValue();
    int digits = 0;
    long remaining = value;
    while (remaining > 0) {
      remaining /= base;
      digits++;
    }
    return digits;
  }

  public static long sizeInBitsForValue(final long value, final int chunkSizeInBits) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (chunkSizeInBits < 1 || chunkSizeInBits > 63) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be in range 1-63. ChunkSize: %d", chunkSizeInBits));
    }
    if (chunkSizeInBits == 1) {
      return Math.addExact(value, 1);
    }
    final long base = (1L << chunkSizeInBits) - 1;
    int digits = 0;
    long remaining = value;
    while (remaining > 0) {
      remaining /= base;
      digits++;
    }
    return ((long) digits + 1) * chunkSizeInBits;
  }

  public long value() {
    return integralValue;
  }

  public int getChunkSizeInBits() {
    return chunkSizeInBits;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue, chunkSizeInBits);
  }

  @Override
  public CommaInteger readFrom(final BitInputStream bitInputStream) {
    if (chunkSizeInBits == 1) {
      long count = 0;
      while (!bitInputStream.readBit().value()) {
        count = Math.addExact(count, 1);
      }
      return new CommaInteger(count, chunkSizeInBits);
    }
    final long comma = commaValue();
    final long base = baseValue();
    long value = 0;
    while (true) {
      final long chunk = BitUtil.readUnsignedLong(bitInputStream, chunkSizeInBits);
      if (chunk == comma) {
        break;
      }
      if (value > (Long.MAX_VALUE - chunk) / base) {
        throw new IllegalArgumentException("Comma decoded value out of range.");
      }
      value = value * base + chunk;
    }
    return new CommaInteger(value, chunkSizeInBits);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (chunkSizeInBits == 1) {
      for (long count = 0; count < integralValue; count++) {
        bitOutputStream.writeBit(Bit.FALSE);
      }
      bitOutputStream.writeBit(Bit.TRUE);
      return;
    }
    final long comma = commaValue();
    final long base = baseValue();
    if (integralValue == 0) {
      BitUtil.writeUnsignedLong(bitOutputStream, comma, chunkSizeInBits);
      return;
    }
    long remaining = integralValue;
    final long[] digits = new long[numberOfDigits(integralValue)];
    for (int digitIter = 0; digitIter < digits.length; digitIter++) {
      digits[digitIter] = remaining % base;
      remaining /= base;
    }
    for (int digitIter = digits.length - 1; digitIter >= 0; digitIter--) {
      BitUtil.writeUnsignedLong(bitOutputStream, digits[digitIter], chunkSizeInBits);
    }
    BitUtil.writeUnsignedLong(bitOutputStream, comma, chunkSizeInBits);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof CommaInteger) {
      return ((CommaInteger) other).value() == this.value();
    } else if (other instanceof Number) {
      return this.value() == ((Number) other).longValue();
    }
    return false;
  }

  @Override
  public String toString() {
    return String.valueOf(integralValue);
  }
}

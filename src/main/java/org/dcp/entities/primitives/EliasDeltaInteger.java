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

import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Elias Delta coded non-negative integer.
 *
 * <p>Value {@code v} is encoded as gamma of {@code floor(log2(v+1))}, followed by the low {@code
 * floor(log2(v+1))} bits of {@code v + 1}.
 */
public class EliasDeltaInteger implements BitStreamSerializable<EliasDeltaInteger> {

  private final long integralValue;

  public EliasDeltaInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public EliasDeltaInteger() {
    this(0);
  }

  private static int bitLengthOfShiftedValue(final long value) {
    if (value == Long.MAX_VALUE) return 64;
    return 64 - Long.numberOfLeadingZeros(value + 1);
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    final int bitLength = bitLengthOfShiftedValue(value);
    final int leadingZeroBits = bitLength - 1;
    return EliasGammaInteger.sizeInBitsForValue(leadingZeroBits) + leadingZeroBits;
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue);
  }

  @Override
  public EliasDeltaInteger readFrom(final BitInputStream bitInputStream) {
    final long leadingZeroBits = new EliasGammaInteger().readFrom(bitInputStream).value();
    if (leadingZeroBits > 63) {
      throw new IllegalArgumentException("Elias Delta value out of range.");
    }
    if (leadingZeroBits == 63) {
      final long remainingBits = BitUtil.readUnsignedLong(bitInputStream, 63);
      if (remainingBits != 0) {
        throw new IllegalArgumentException("Elias Delta value out of range.");
      }
      return new EliasDeltaInteger(Long.MAX_VALUE);
    }
    final long remainingBits = BitUtil.readUnsignedLong(bitInputStream, (int) leadingZeroBits);
    final long decodedValue = ((1L << leadingZeroBits) | remainingBits) - 1;
    return new EliasDeltaInteger(decodedValue);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (integralValue == Long.MAX_VALUE) {
      new EliasGammaInteger(63).writeTo(bitOutputStream);
      BitUtil.writeUnsignedLong(bitOutputStream, 0, 63);
      return;
    }
    final long shiftedValue = integralValue + 1;
    final int bitLength = 64 - Long.numberOfLeadingZeros(shiftedValue);
    final int leadingZeroBits = bitLength - 1;
    new EliasGammaInteger(leadingZeroBits).writeTo(bitOutputStream);
    BitUtil.writeUnsignedLong(bitOutputStream, shiftedValue, leadingZeroBits);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof EliasDeltaInteger) {
      return ((EliasDeltaInteger) other).value() == this.value();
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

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
 * Elias Gamma coded non-negative integer.
 *
 * <p>Value {@code v} is encoded as gamma of {@code v + 1}: floor(log2(v+1)) zero bits, followed by
 * the binary representation of {@code v + 1}. Value 0 is encoded as {@code 1}.
 */
public class EliasGammaInteger implements BitStreamSerializable<EliasGammaInteger> {

  private final long integralValue;

  public EliasGammaInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public EliasGammaInteger() {
    this(0);
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (value == Long.MAX_VALUE) {
      return 127;
    }
    final long shiftedValue = value + 1;
    final int bitLength = 64 - Long.numberOfLeadingZeros(shiftedValue);
    final int leadingZeroBits = bitLength - 1;
    return leadingZeroBits * 2 + 1;
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue);
  }

  @Override
  public EliasGammaInteger readFrom(final BitInputStream bitInputStream) {
    int leadingZeroBits = 0;
    while (!bitInputStream.readBit().value()) {
      leadingZeroBits++;
      if (leadingZeroBits > 63) {
        throw new IllegalArgumentException("Elias Gamma value out of range.");
      }
    }
    if (leadingZeroBits == 63) {
      final long remainingBits = BitUtil.readUnsignedLong(bitInputStream, 63);
      if (remainingBits != 0) {
        throw new IllegalArgumentException("Elias Gamma value out of range.");
      }
      return new EliasGammaInteger(Long.MAX_VALUE);
    }
    final long remainingBits = BitUtil.readUnsignedLong(bitInputStream, leadingZeroBits);
    final long decodedValue = ((1L << leadingZeroBits) | remainingBits) - 1;
    return new EliasGammaInteger(decodedValue);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (integralValue == Long.MAX_VALUE) {
      for (int bitIter = 0; bitIter < 63; bitIter++) {
        bitOutputStream.writeBit(Bit.FALSE);
      }
      bitOutputStream.writeBit(Bit.TRUE);
      for (int bitIter = 0; bitIter < 63; bitIter++) {
        bitOutputStream.writeBit(Bit.FALSE);
      }
      return;
    }
    final long shiftedValue = integralValue + 1;
    final int bitLength = 64 - Long.numberOfLeadingZeros(shiftedValue);
    final int leadingZeroBits = bitLength - 1;
    for (int bitIter = 0; bitIter < leadingZeroBits; bitIter++) {
      bitOutputStream.writeBit(Bit.FALSE);
    }
    BitUtil.writeUnsignedLong(bitOutputStream, shiftedValue, bitLength);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof EliasGammaInteger) {
      return ((EliasGammaInteger) other).value() == this.value();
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

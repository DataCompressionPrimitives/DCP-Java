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

/**
 * Arbitrary precision unsigned integer with a fixed bit width.
 *
 * <p>Serialized as the big-endian binary representation of the value using exactly {@code
 * sizeInBits} bits.
 */
public class BigUnsignedInteger implements BitStreamSerializable<BigUnsignedInteger> {

  private final java.math.BigInteger integralValue;
  private final int sizeInBits;

  public BigUnsignedInteger(final java.math.BigInteger integralValue, final int sizeInBits) {
    if (integralValue == null) {
      throw new IllegalArgumentException("Value must not be null.");
    }
    if (integralValue.signum() < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %s", integralValue));
    }
    if (sizeInBits < 0) {
      throw new IllegalArgumentException(
          String.format("Size cannot be negative. Size: %d", sizeInBits));
    }
    if (integralValue.bitLength() > sizeInBits) {
      throw new IllegalArgumentException(
          String.format(
              "Value does not fit in given size. Value: %s Size: %d", integralValue, sizeInBits));
    }
    this.integralValue = integralValue;
    this.sizeInBits = sizeInBits;
  }

  public BigUnsignedInteger(final int sizeInBits) {
    this(java.math.BigInteger.ZERO, sizeInBits);
  }

  public java.math.BigInteger value() {
    return integralValue;
  }

  public int getSizeInBits() {
    return sizeInBits;
  }

  @Override
  public BigUnsignedInteger readFrom(final BitInputStream bitInputStream) {
    java.math.BigInteger decodedValue = java.math.BigInteger.ZERO;
    for (int bitIter = 0; bitIter < sizeInBits; bitIter++) {
      decodedValue = decodedValue.shiftLeft(1);
      if (bitInputStream.readBit().value()) {
        decodedValue = decodedValue.or(java.math.BigInteger.ONE);
      }
    }
    return new BigUnsignedInteger(decodedValue, sizeInBits);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    for (int bitIter = sizeInBits - 1; bitIter >= 0; bitIter--) {
      bitOutputStream.writeBit(Bit.valueOf(integralValue.testBit(bitIter)));
    }
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof BigUnsignedInteger) {
      return integralValue.equals(((BigUnsignedInteger) other).value());
    } else if (other instanceof java.math.BigInteger) {
      return integralValue.equals(other);
    } else if (other instanceof Number) {
      return integralValue.equals(java.math.BigInteger.valueOf(((Number) other).longValue()));
    }
    return false;
  }

  @Override
  public String toString() {
    return integralValue.toString();
  }
}

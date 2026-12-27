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

/**
 * Arbitrary precision signed integer with a fixed bit width.
 *
 * <p>Encoded in sign-magnitude form: one sign bit followed by the unsigned magnitude in {@code
 * sizeInBits - 1} bits.
 */
public class BigInteger implements BitStreamSerializable<BigInteger> {

  private final java.math.BigInteger integralValue;
  private final int sizeInBits;

  public BigInteger(final java.math.BigInteger integralValue, final int sizeInBits) {
    if (integralValue == null) {
      throw new IllegalArgumentException("Value must not be null.");
    }
    if (sizeInBits < 1) {
      throw new IllegalArgumentException(
          String.format("Size must be at least 1. Size: %d", sizeInBits));
    }
    final java.math.BigInteger magnitude = integralValue.abs();
    if (magnitude.bitLength() > sizeInBits - 1) {
      throw new IllegalArgumentException(
          String.format(
              "Value does not fit in given size. Value: %s Size: %d", integralValue, sizeInBits));
    }
    this.integralValue = integralValue;
    this.sizeInBits = sizeInBits;
  }

  public BigInteger(final int sizeInBits) {
    this(java.math.BigInteger.ZERO, sizeInBits);
  }

  public java.math.BigInteger value() {
    return integralValue;
  }

  public int getSizeInBits() {
    return sizeInBits;
  }

  @Override
  public BigInteger readFrom(final BitInputStream bitInputStream) {
    final boolean isNegative = new Boolean().readFrom(bitInputStream).value();
    final java.math.BigInteger magnitude =
        new BigUnsignedInteger(sizeInBits - 1).readFrom(bitInputStream).value();
    return new BigInteger(isNegative ? magnitude.negate() : magnitude, sizeInBits);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final boolean isNegative = integralValue.signum() < 0;
    new Boolean(isNegative).writeTo(bitOutputStream);
    final java.math.BigInteger magnitude = integralValue.abs();
    new BigUnsignedInteger(magnitude, sizeInBits - 1).writeTo(bitOutputStream);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof BigInteger) {
      return integralValue.equals(((BigInteger) other).value());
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

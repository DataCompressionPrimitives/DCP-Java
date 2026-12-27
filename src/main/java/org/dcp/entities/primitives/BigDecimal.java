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
 * Arbitrary precision decimal with fixed-width signed serialization.
 *
 * <p>The value is represented by its unscaled integer and decimal scale as in {@link
 * java.math.BigDecimal}. Both are written in sign-magnitude form using {@link BigInteger}: first
 * the unscaled value in {@code valueBits} bits, then the scale in {@code scaleBits} bits.
 */
public class BigDecimal implements BitStreamSerializable<BigDecimal> {

  private final java.math.BigDecimal decimalValue;
  private final int valueBits;
  private final int scaleBits;

  public BigDecimal(
      final java.math.BigDecimal decimalValue, final int valueBits, final int scaleBits) {
    if (decimalValue == null) {
      throw new IllegalArgumentException("Value must not be null.");
    }
    if (valueBits < 1) {
      throw new IllegalArgumentException(
          String.format("Value size must be at least 1. Size: %d", valueBits));
    }
    if (scaleBits < 1) {
      throw new IllegalArgumentException(
          String.format("Scale size must be at least 1. Size: %d", scaleBits));
    }
    final java.math.BigInteger unscaledValue = decimalValue.unscaledValue();
    if (unscaledValue.abs().bitLength() > valueBits - 1) {
      throw new IllegalArgumentException(
          String.format(
              "Unscaled value does not fit in given size. Value: %s Size: %d",
              unscaledValue, valueBits));
    }
    final java.math.BigInteger scaleValue = java.math.BigInteger.valueOf(decimalValue.scale());
    if (scaleValue.abs().bitLength() > scaleBits - 1) {
      throw new IllegalArgumentException(
          String.format(
              "Scale does not fit in given size. Scale: %d Size: %d",
              decimalValue.scale(), scaleBits));
    }
    this.decimalValue = decimalValue;
    this.valueBits = valueBits;
    this.scaleBits = scaleBits;
  }

  public BigDecimal(final int valueBits, final int scaleBits) {
    this(java.math.BigDecimal.ZERO, valueBits, scaleBits);
  }

  public java.math.BigDecimal value() {
    return decimalValue;
  }

  public int getValueBits() {
    return valueBits;
  }

  public int getScaleBits() {
    return scaleBits;
  }

  public long getSizeInBits() {
    return (long) valueBits + scaleBits;
  }

  @Override
  public BigDecimal readFrom(final BitInputStream bitInputStream) {
    final java.math.BigInteger unscaledValue =
        new BigInteger(valueBits).readFrom(bitInputStream).value();
    final java.math.BigInteger scaleValue =
        new BigInteger(scaleBits).readFrom(bitInputStream).value();
    if (scaleValue.compareTo(java.math.BigInteger.valueOf(java.lang.Integer.MIN_VALUE)) < 0
        || scaleValue.compareTo(java.math.BigInteger.valueOf(java.lang.Integer.MAX_VALUE)) > 0) {
      throw new IllegalArgumentException(
          String.format("Decoded scale out of range. Scale: %s", scaleValue));
    }
    return new BigDecimal(
        new java.math.BigDecimal(unscaledValue, scaleValue.intValue()), valueBits, scaleBits);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new BigInteger(decimalValue.unscaledValue(), valueBits).writeTo(bitOutputStream);
    new BigInteger(java.math.BigInteger.valueOf(decimalValue.scale()), scaleBits)
        .writeTo(bitOutputStream);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof BigDecimal) {
      return decimalValue.equals(((BigDecimal) other).value());
    } else if (other instanceof java.math.BigDecimal) {
      return decimalValue.equals(other);
    }
    return false;
  }

  @Override
  public String toString() {
    return decimalValue.toPlainString();
  }
}

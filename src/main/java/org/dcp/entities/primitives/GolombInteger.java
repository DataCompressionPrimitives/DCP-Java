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
 * Golomb coded non-negative integer with parameter {@code m >= 1}.
 *
 * <p>The quotient {@code value / m} is written using unary coding (ones followed by a zero), and
 * the remainder is written using truncated binary coding.
 */
public class GolombInteger implements BitStreamSerializable<GolombInteger> {

  private final long integralValue;
  private final long parameter;

  public GolombInteger(final long integralValue, final long parameter) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (parameter < 1) {
      throw new IllegalArgumentException(
          String.format("Golomb parameter m must be >= 1. m: %d", parameter));
    }
    this.integralValue = integralValue;
    this.parameter = parameter;
  }

  public GolombInteger(final long integralValue) {
    this(integralValue, 1);
  }

  public static long sizeInBitsForValue(final long value, final long parameter) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (parameter < 1) {
      throw new IllegalArgumentException(
          String.format("Golomb parameter m must be >= 1. m: %d", parameter));
    }
    final long quotient = value / parameter;
    if (parameter == 1) {
      return Math.addExact(quotient, 1);
    }
    final long remainder = value % parameter;
    return Math.addExact(
        Math.addExact(quotient, 1), GolombUtil.truncatedBinarySizeInBits(remainder, parameter));
  }

  public long value() {
    return integralValue;
  }

  public long getParameter() {
    return parameter;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue, parameter);
  }

  @Override
  public GolombInteger readFrom(final BitInputStream bitInputStream) {
    final long quotient = new UnaryInteger().readFrom(bitInputStream).value();
    if (parameter == 1) {
      return new GolombInteger(quotient, parameter);
    }
    final long remainder = GolombUtil.readTruncatedBinary(bitInputStream, parameter);
    return new GolombInteger(GolombUtil.checkedCombine(quotient, parameter, remainder), parameter);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final long quotient = integralValue / parameter;
    new UnaryInteger(quotient).writeTo(bitOutputStream);
    if (parameter == 1) return;
    final long remainder = integralValue % parameter;
    GolombUtil.writeTruncatedBinary(bitOutputStream, remainder, parameter);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof GolombInteger) {
      return ((GolombInteger) other).value() == this.value();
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

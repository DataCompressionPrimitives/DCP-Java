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
 * Gamma-Golomb coded non-negative integer with parameter {@code m >= 1}.
 *
 * <p>Like Golomb coding, but the quotient is written with an Elias Gamma code instead of unary.
 */
public class GammaGolombInteger implements BitStreamSerializable<GammaGolombInteger> {

  private final long integralValue;
  private final long parameter;

  public GammaGolombInteger(final long integralValue, final long parameter) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (parameter < 1) {
      throw new IllegalArgumentException(
          String.format("Gamma-Golomb parameter m must be >= 1. m: %d", parameter));
    }
    this.integralValue = integralValue;
    this.parameter = parameter;
  }

  public GammaGolombInteger(final long integralValue) {
    this(integralValue, 1);
  }

  public static long sizeInBitsForValue(final long value, final long parameter) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (parameter < 1) {
      throw new IllegalArgumentException(
          String.format("Gamma-Golomb parameter m must be >= 1. m: %d", parameter));
    }
    final long quotient = value / parameter;
    long totalBits = EliasGammaInteger.sizeInBitsForValue(quotient);
    if (parameter > 1) {
      totalBits += GolombUtil.truncatedBinarySizeInBits(value % parameter, parameter);
    }
    return totalBits;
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
  public GammaGolombInteger readFrom(final BitInputStream bitInputStream) {
    final long quotient = new EliasGammaInteger().readFrom(bitInputStream).value();
    if (parameter == 1) {
      return new GammaGolombInteger(quotient, parameter);
    }
    final long remainder = GolombUtil.readTruncatedBinary(bitInputStream, parameter);
    return new GammaGolombInteger(
        GolombUtil.checkedCombine(quotient, parameter, remainder), parameter);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final long quotient = integralValue / parameter;
    new EliasGammaInteger(quotient).writeTo(bitOutputStream);
    if (parameter == 1) return;
    final long remainder = integralValue % parameter;
    GolombUtil.writeTruncatedBinary(bitOutputStream, remainder, parameter);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof GammaGolombInteger) {
      return ((GammaGolombInteger) other).value() == this.value();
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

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
 * Exponential-Golomb coded non-negative integer with order {@code k >= 0}.
 *
 * <p>Equivalent to Gamma-Golomb coding with parameter {@code 2^k}: the quotient {@code value >> k}
 * is written using Elias Gamma coding, followed by the low {@code k} bits.
 */
public class ExponentialGolombInteger implements BitStreamSerializable<ExponentialGolombInteger> {

  private final long integralValue;
  private final int parameter;

  public ExponentialGolombInteger(final long integralValue, final int parameter) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (parameter < 0 || parameter > 63) {
      throw new IllegalArgumentException(
          String.format("Exponential-Golomb order k must be in range 0-63. k: %d", parameter));
    }
    this.integralValue = integralValue;
    this.parameter = parameter;
  }

  public ExponentialGolombInteger(final long integralValue) {
    this(integralValue, 0);
  }

  public static long sizeInBitsForValue(final long value, final int parameter) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (parameter < 0 || parameter > 63) {
      throw new IllegalArgumentException(
          String.format("Exponential-Golomb order k must be in range 0-63. k: %d", parameter));
    }
    final long quotient = (parameter == 63) ? 0 : (value >>> parameter);
    return Math.addExact(EliasGammaInteger.sizeInBitsForValue(quotient), parameter);
  }

  public long value() {
    return integralValue;
  }

  public int getParameter() {
    return parameter;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue, parameter);
  }

  @Override
  public ExponentialGolombInteger readFrom(final BitInputStream bitInputStream) {
    final long quotient = new EliasGammaInteger().readFrom(bitInputStream).value();
    if (parameter == 0) {
      return new ExponentialGolombInteger(quotient, parameter);
    }
    final long remainder = BitUtil.readUnsignedLong(bitInputStream, parameter);
    if (parameter == 63) {
      if (quotient != 0) {
        throw new IllegalArgumentException("Exponential-Golomb decoded value out of range.");
      }
      return new ExponentialGolombInteger(remainder, parameter);
    }
    if (quotient > (Long.MAX_VALUE >>> parameter)) {
      throw new IllegalArgumentException("Exponential-Golomb decoded value out of range.");
    }
    return new ExponentialGolombInteger((quotient << parameter) | remainder, parameter);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final long quotient = (parameter == 63) ? 0 : (integralValue >>> parameter);
    new EliasGammaInteger(quotient).writeTo(bitOutputStream);
    if (parameter > 0) {
      BitUtil.writeUnsignedLong(bitOutputStream, integralValue, parameter);
    }
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof ExponentialGolombInteger) {
      return ((ExponentialGolombInteger) other).value() == this.value();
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

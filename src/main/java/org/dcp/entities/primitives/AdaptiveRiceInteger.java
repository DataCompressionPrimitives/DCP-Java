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
 * Adaptive Rice coded non-negative integer.
 *
 * <p>Each value is encoded as an Elias Gamma coded quotient followed by {@code k} remainder bits.
 * The parameter {@code k} is adjusted after each value: it decreases when the quotient is zero and
 * increases when the quotient is at least 7. The adjusted parameter for the next value is exposed
 * through {@link #getNextParameter()}.
 */
public class AdaptiveRiceInteger implements BitStreamSerializable<AdaptiveRiceInteger> {

  private static final long QUOTIENT_LOW = 0;
  private static final long QUOTIENT_HIGH = 7;
  private static final int MAXIMUM_K = 60;

  private final long integralValue;
  private final int parameter;
  private final int nextParameter;

  public AdaptiveRiceInteger(final long integralValue, final int parameter) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (parameter < 0 || parameter > 63) {
      throw new IllegalArgumentException(
          String.format("Adaptive Rice parameter k must be in range 0-63. k: %d", parameter));
    }
    this.integralValue = integralValue;
    this.parameter = parameter;
    final long quotient = (parameter == 63) ? 0 : (integralValue >>> parameter);
    this.nextParameter = adjustParameter(parameter, quotient);
  }

  public AdaptiveRiceInteger(final int parameter) {
    this(0, parameter);
  }

  private static int adjustParameter(final int parameter, final long quotient) {
    if (quotient <= QUOTIENT_LOW && parameter > 0) {
      return parameter - 1;
    }
    if (quotient >= QUOTIENT_HIGH && parameter < MAXIMUM_K) {
      return parameter + 1;
    }
    return parameter;
  }

  public long value() {
    return integralValue;
  }

  public int getParameter() {
    return parameter;
  }

  public int getNextParameter() {
    return nextParameter;
  }

  public long getSizeInBits() {
    final long quotient = (parameter == 63) ? 0 : (integralValue >>> parameter);
    return Math.addExact(EliasGammaInteger.sizeInBitsForValue(quotient), parameter);
  }

  @Override
  public AdaptiveRiceInteger readFrom(final BitInputStream bitInputStream) {
    final int parameterUsed = parameter;
    final long quotient = new EliasGammaInteger().readFrom(bitInputStream).value();
    long decodedValue;
    if (parameterUsed == 0) {
      decodedValue = quotient;
    } else {
      final long remainder = BitUtil.readUnsignedLong(bitInputStream, parameterUsed);
      if (parameterUsed == 63) {
        if (quotient != 0) {
          throw new IllegalArgumentException("Adaptive Rice decoded value out of range.");
        }
        decodedValue = remainder;
      } else {
        if (quotient > (Long.MAX_VALUE >>> parameterUsed)) {
          throw new IllegalArgumentException("Adaptive Rice decoded value out of range.");
        }
        decodedValue = (quotient << parameterUsed) | remainder;
      }
    }
    return new AdaptiveRiceInteger(decodedValue, parameterUsed);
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

    if (other instanceof AdaptiveRiceInteger) {
      return ((AdaptiveRiceInteger) other).value() == this.value();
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

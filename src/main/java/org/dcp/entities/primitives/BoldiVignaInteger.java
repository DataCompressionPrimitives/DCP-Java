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
 * Boldi-Vigna Zeta coded non-negative integer with parameter {@code 1 <= k <= 15}.
 *
 * <p>Zeta-1 is equivalent to Elias Gamma coding. For {@code k > 1}, a unary prefix {@code h} (zeros
 * followed by a one) is written, followed by the minimal binary representation of the remaining
 * value.
 */
public class BoldiVignaInteger implements BitStreamSerializable<BoldiVignaInteger> {

  private final long integralValue;
  private final int parameter;

  public BoldiVignaInteger(final long integralValue, final int parameter) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (parameter < 1 || parameter > 15) {
      throw new IllegalArgumentException(
          String.format("Boldi-Vigna parameter k must be in range 1-15. k: %d", parameter));
    }
    this.integralValue = integralValue;
    this.parameter = parameter;
  }

  public BoldiVignaInteger(final long integralValue) {
    this(integralValue, 1);
  }

  private static int floorLog2OfShifted(final long value) {
    if (value == Long.MAX_VALUE) return 63;
    return 63 - Long.numberOfLeadingZeros(value + 1);
  }

  public static long sizeInBitsForValue(final long value, final int parameter) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (parameter < 1 || parameter > 15) {
      throw new IllegalArgumentException(
          String.format("Boldi-Vigna parameter k must be in range 1-15. k: %d", parameter));
    }
    if (parameter == 1) {
      return EliasGammaInteger.sizeInBitsForValue(value);
    }
    final int floorLog2 = floorLog2OfShifted(value);
    final int h = floorLog2 / parameter;
    final int hk = h * parameter;
    final int bitCount = hk + parameter;
    final long shiftedValue = (value == Long.MAX_VALUE) ? Long.MIN_VALUE : (value + 1);
    final long threshold = 1L << hk;
    final long remainder = shiftedValue - threshold;
    final long remainderBits =
        (Long.compareUnsigned(remainder, threshold) < 0) ? (bitCount - 1) : bitCount;
    return Math.addExact(h + 1, remainderBits);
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
  public BoldiVignaInteger readFrom(final BitInputStream bitInputStream) {
    if (parameter == 1) {
      final long decodedValue = new EliasGammaInteger().readFrom(bitInputStream).value();
      return new BoldiVignaInteger(decodedValue, 1);
    }
    int h = 0;
    while (!bitInputStream.readBit().value()) {
      h++;
      if (h > 64) {
        throw new IllegalArgumentException("Boldi-Vigna value out of range.");
      }
    }
    final int hk = h * parameter;
    if (hk > 63) {
      throw new IllegalArgumentException("Boldi-Vigna value out of range.");
    }
    final long threshold = 1L << hk;
    final int bitCount = hk + parameter;
    final long firstBits = BitUtil.readUnsignedLong(bitInputStream, bitCount - 1);
    long remainder;
    if (Long.compareUnsigned(firstBits, threshold) < 0) {
      remainder = firstBits;
    } else {
      final long extraBit = bitInputStream.readBit().intValue();
      remainder = ((firstBits << 1) | extraBit) - threshold;
    }
    final long decodedValue = threshold + remainder - 1;
    return new BoldiVignaInteger(decodedValue, parameter);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (parameter == 1) {
      new EliasGammaInteger(integralValue).writeTo(bitOutputStream);
      return;
    }
    final int floorLog2 = floorLog2OfShifted(integralValue);
    final int h = floorLog2 / parameter;
    final int hk = h * parameter;
    final int bitCount = hk + parameter;
    final long shiftedValue =
        (integralValue == Long.MAX_VALUE) ? Long.MIN_VALUE : (integralValue + 1);
    final long threshold = 1L << hk;
    final long remainder = shiftedValue - threshold;
    for (int prefixIter = 0; prefixIter < h; prefixIter++) {
      bitOutputStream.writeBit(Bit.FALSE);
    }
    bitOutputStream.writeBit(Bit.TRUE);
    if (Long.compareUnsigned(remainder, threshold) < 0) {
      BitUtil.writeUnsignedLong(bitOutputStream, remainder, bitCount - 1);
    } else {
      BitUtil.writeUnsignedLong(bitOutputStream, remainder + threshold, bitCount);
    }
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof BoldiVignaInteger) {
      return ((BoldiVignaInteger) other).value() == this.value();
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

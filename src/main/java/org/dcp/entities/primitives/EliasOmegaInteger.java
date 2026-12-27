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

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Elias Omega coded non-negative integer.
 *
 * <p>Value {@code v} is encoded as omega of {@code v + 1}. The chain of {@code floor(log2(n))}
 * values is written from smallest to largest in binary, followed by a zero terminator.
 */
public class EliasOmegaInteger implements BitStreamSerializable<EliasOmegaInteger> {

  private final long integralValue;

  public EliasOmegaInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public EliasOmegaInteger() {
    this(0);
  }

  private static int bitLengthOfUnsigned(final long value) {
    if (value == 0) return 0;
    return 64 - Long.numberOfLeadingZeros(value);
  }

  private static List<long[]> encodeGroups(final long integralValue) {
    final List<long[]> groups = new ArrayList<>();
    long currentValue;
    int currentBitLength;
    if (integralValue == Long.MAX_VALUE) {
      currentValue = Long.MIN_VALUE; // 2^63 as an unsigned bit pattern
      currentBitLength = 64;
    } else {
      currentValue = integralValue + 1;
      currentBitLength = bitLengthOfUnsigned(currentValue);
    }
    while (currentValue != 1) {
      groups.add(new long[] {currentValue, currentBitLength});
      final long nextValue = currentBitLength - 1;
      currentValue = nextValue;
      currentBitLength = bitLengthOfUnsigned(currentValue);
    }
    return groups;
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (value == 0) return 1;
    final List<long[]> groups = encodeGroups(value);
    int totalBits = 1; // zero terminator
    for (final long[] group : groups) {
      totalBits += (int) group[1];
    }
    return totalBits;
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue);
  }

  @Override
  public EliasOmegaInteger readFrom(final BitInputStream bitInputStream) {
    long state = 1;
    while (bitInputStream.readBit().value()) {
      if (state < 1 || state > 63) {
        throw new IllegalArgumentException("Elias Omega value out of range.");
      }
      final int bitsToRead = (int) state;
      final long nextBits = BitUtil.readUnsignedLong(bitInputStream, bitsToRead);
      if (bitsToRead == 63) {
        if (nextBits != 0) {
          throw new IllegalArgumentException("Elias Omega value out of range.");
        }
        state = Long.MIN_VALUE;
      } else {
        state = (1L << bitsToRead) | nextBits;
      }
    }
    return new EliasOmegaInteger(state - 1);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (integralValue == 0) {
      bitOutputStream.writeBit(Bit.FALSE);
      return;
    }
    final List<long[]> groups = encodeGroups(integralValue);
    for (int groupIter = groups.size() - 1; groupIter >= 0; groupIter--) {
      final long[] group = groups.get(groupIter);
      BitUtil.writeUnsignedLong(bitOutputStream, group[0], (int) group[1]);
    }
    bitOutputStream.writeBit(Bit.FALSE);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof EliasOmegaInteger) {
      return ((EliasOmegaInteger) other).value() == this.value();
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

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
 * Levenstein (Levenshtein) coded non-negative integer.
 *
 * <p>Value 0 is encoded as {@code 0}. Positive values are preceded by a unary count of the number
 * of binary groups that follow.
 */
public class LevensteinInteger implements BitStreamSerializable<LevensteinInteger> {

  private final long integralValue;

  public LevensteinInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public LevensteinInteger() {
    this(0);
  }

  private static int floorLog2(final long value) {
    return 63 - Long.numberOfLeadingZeros(value);
  }

  private static List<long[]> encodeLevels(final long value) {
    final List<long[]> levels = new ArrayList<>();
    long currentValue = value;
    while (currentValue > 1) {
      final int width = floorLog2(currentValue);
      levels.add(new long[] {currentValue, width});
      currentValue = width;
    }
    return levels;
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (value == 0) return 1;
    final List<long[]> levels = encodeLevels(value);
    int totalBits = levels.size() + 2; // unary count (levels+1) ones plus a zero
    for (final long[] level : levels) {
      totalBits += (int) level[1];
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
  public LevensteinInteger readFrom(final BitInputStream bitInputStream) {
    int groupCount = 0;
    while (bitInputStream.readBit().value()) {
      groupCount++;
      if (groupCount > 64) {
        throw new IllegalArgumentException("Levenstein value out of range.");
      }
    }
    if (groupCount == 0) {
      return new LevensteinInteger(0);
    }
    long state = 1;
    for (int groupIter = 1; groupIter < groupCount; groupIter++) {
      if (state > 62) {
        throw new IllegalArgumentException("Levenstein value out of range.");
      }
      final long nextBits = BitUtil.readUnsignedLong(bitInputStream, (int) state);
      state = (1L << state) | nextBits;
    }
    return new LevensteinInteger(state);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (integralValue == 0) {
      bitOutputStream.writeBit(Bit.FALSE);
      return;
    }
    final List<long[]> levels = encodeLevels(integralValue);
    final int groupCount = levels.size() + 1;
    for (int countIter = 0; countIter < groupCount; countIter++) {
      bitOutputStream.writeBit(Bit.TRUE);
    }
    bitOutputStream.writeBit(Bit.FALSE);
    for (int levelIter = levels.size() - 1; levelIter >= 0; levelIter--) {
      final long[] level = levels.get(levelIter);
      BitUtil.writeUnsignedLong(bitOutputStream, level[0], (int) level[1]);
    }
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof LevensteinInteger) {
      return ((LevensteinInteger) other).value() == this.value();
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

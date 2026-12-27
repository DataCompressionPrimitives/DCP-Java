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

import java.util.Arrays;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Start-Stop (start-step-stop) coded non-negative integer.
 *
 * <p>The parameters are increments to the cumulative width of each stage. Each non-final stage is
 * preceded by a unary prefix of its zero-based stage index followed by a one; the final stage is
 * preceded by zeros only. The data field uses the cumulative width of the selected stage.
 */
public class StartStopInteger implements BitStreamSerializable<StartStopInteger> {

  private final long integralValue;
  private final int[] stepBits;
  private final int[] stageWidths;
  private final long[] stageMinimums;
  private final long[] stageMaximums;

  public StartStopInteger(final long integralValue, final int... stepBits) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (stepBits == null || stepBits.length == 0) {
      throw new IllegalArgumentException("At least one step width is required.");
    }
    final int[] copiedSteps = Arrays.copyOf(stepBits, stepBits.length);
    final int[] widths = new int[copiedSteps.length];
    final long[] minimums = new long[copiedSteps.length];
    final long[] maximums = new long[copiedSteps.length];
    int cumulativeWidth = 0;
    long cumulativeOffset = 0;
    for (int stageIter = 0; stageIter < copiedSteps.length; stageIter++) {
      final int step = copiedSteps[stageIter];
      if (step < 0) {
        throw new IllegalArgumentException(
            String.format("Step width cannot be negative. Step: %d", step));
      }
      if (cumulativeWidth + step > 63) {
        throw new IllegalArgumentException(
            String.format("Cumulative width cannot exceed 63. Width: %d", cumulativeWidth + step));
      }
      cumulativeWidth += step;
      widths[stageIter] = cumulativeWidth;
      minimums[stageIter] = cumulativeOffset;
      final boolean lastStage = (stageIter == copiedSteps.length - 1);
      if (cumulativeWidth == 63) {
        if (!lastStage) {
          throw new IllegalArgumentException("A non-final Start-Stop stage cannot have width 63.");
        }
        maximums[stageIter] = Long.MAX_VALUE;
      } else {
        final long rangeSize = 1L << cumulativeWidth;
        if (!lastStage) {
          try {
            cumulativeOffset = Math.addExact(cumulativeOffset, rangeSize);
          } catch (ArithmeticException arithmeticException) {
            throw new IllegalArgumentException(
                "Start-Stop stage ranges overflow.", arithmeticException);
          }
        }
        maximums[stageIter] = Math.addExact(minimums[stageIter], rangeSize - 1);
      }
    }
    this.stepBits = copiedSteps;
    this.stageWidths = widths;
    this.stageMinimums = minimums;
    this.stageMaximums = maximums;
    if (integralValue > maximums[maximums.length - 1]) {
      throw new IllegalArgumentException(
          String.format(
              "Value does not fit in Start-Stop stages. Value: %d Maximum: %d",
              integralValue, maximums[maximums.length - 1]));
    }
    this.integralValue = integralValue;
  }

  public StartStopInteger(final int[] stepBits) {
    this(0, stepBits);
  }

  private int findStage(final long value) {
    for (int stageIter = 0; stageIter < stageMaximums.length; stageIter++) {
      if (value <= stageMaximums[stageIter]) {
        return stageIter;
      }
    }
    throw new IllegalArgumentException("Value does not fit in Start-Stop stages.");
  }

  private static int prefixLength(final int stageIter, final int stageCount) {
    if (stageIter == stageCount - 1) {
      return stageCount - 1;
    }
    return stageIter + 1;
  }

  public static long sizeInBitsForValue(final long value, final int... stepBits) {
    if (stepBits == null || stepBits.length == 0) {
      throw new IllegalArgumentException("At least one step width is required.");
    }
    final StartStopInteger probe = new StartStopInteger(value, stepBits);
    final int stageIter = probe.findStage(value);
    return prefixLength(stageIter, stepBits.length) + probe.stageWidths[stageIter];
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    final int stageIter = findStage(integralValue);
    return prefixLength(stageIter, stepBits.length) + stageWidths[stageIter];
  }

  @Override
  public StartStopInteger readFrom(final BitInputStream bitInputStream) {
    final int stageCount = stepBits.length;
    final int stageIter;
    if (stageCount == 1) {
      stageIter = 0;
    } else {
      int zeroCount = 0;
      boolean foundOne = false;
      while (zeroCount < stageCount - 1) {
        if (bitInputStream.readBit().value()) {
          foundOne = true;
          break;
        }
        zeroCount++;
      }
      if (foundOne) {
        if (zeroCount >= stageCount - 1) {
          throw new IllegalArgumentException("Invalid Start-Stop prefix.");
        }
        stageIter = zeroCount;
      } else {
        stageIter = stageCount - 1;
      }
    }
    final long dataValue = BitUtil.readUnsignedLong(bitInputStream, stageWidths[stageIter]);
    final long decodedValue;
    try {
      decodedValue = Math.addExact(stageMinimums[stageIter], dataValue);
    } catch (ArithmeticException arithmeticException) {
      throw new IllegalArgumentException(
          "Start-Stop decoded value out of range.", arithmeticException);
    }
    if (decodedValue < 0 || decodedValue > stageMaximums[stageIter]) {
      throw new IllegalArgumentException("Start-Stop decoded value out of range.");
    }
    return new StartStopInteger(decodedValue, stepBits);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final int stageIter = findStage(integralValue);
    final int stageCount = stepBits.length;
    final int prefixLength = prefixLength(stageIter, stageCount);
    if (stageIter == stageCount - 1) {
      for (int prefixIter = 0; prefixIter < prefixLength; prefixIter++) {
        bitOutputStream.writeBit(Bit.FALSE);
      }
    } else {
      for (int prefixIter = 0; prefixIter < prefixLength - 1; prefixIter++) {
        bitOutputStream.writeBit(Bit.FALSE);
      }
      bitOutputStream.writeBit(Bit.TRUE);
    }
    final long dataValue = integralValue - stageMinimums[stageIter];
    BitUtil.writeUnsignedLong(bitOutputStream, dataValue, stageWidths[stageIter]);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof StartStopInteger) {
      return ((StartStopInteger) other).value() == this.value();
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

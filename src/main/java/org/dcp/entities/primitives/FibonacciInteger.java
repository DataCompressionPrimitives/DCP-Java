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
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Fibonacci (C1, order 2) coded non-negative integer.
 *
 * <p>Value {@code v} is represented as {@code v + 1} using Zeckendorf's theorem over Fibonacci
 * numbers 1, 2, 3, 5, 8, ... The digits are written starting with the lowest Fibonacci position and
 * followed by a terminating one bit, so every codeword ends in {@code 11}.
 */
public class FibonacciInteger implements BitStreamSerializable<FibonacciInteger> {

  private static final long[] FIBONACCI_NUMBERS;

  static {
    final List<Long> fibonacciList = new ArrayList<>();
    fibonacciList.add(1L);
    fibonacciList.add(2L);
    while (true) {
      final long lastValue = fibonacciList.get(fibonacciList.size() - 1);
      final long previousValue = fibonacciList.get(fibonacciList.size() - 2);
      if (lastValue > Long.MAX_VALUE - previousValue) break;
      fibonacciList.add(lastValue + previousValue);
    }
    FIBONACCI_NUMBERS = new long[fibonacciList.size()];
    for (int index = 0; index < FIBONACCI_NUMBERS.length; index++) {
      FIBONACCI_NUMBERS[index] = fibonacciList.get(index);
    }
  }

  private final long integralValue;

  public FibonacciInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public FibonacciInteger() {
    this(0);
  }

  private static long shiftedUnsignedValue(final long value) {
    return (value == Long.MAX_VALUE) ? Long.MIN_VALUE : (value + 1);
  }

  private static int highestIndex(final long shiftedValue) {
    for (int index = FIBONACCI_NUMBERS.length - 1; index >= 0; index--) {
      if (Long.compareUnsigned(shiftedValue, FIBONACCI_NUMBERS[index]) >= 0) {
        return index;
      }
    }
    return -1;
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    final int highestIndex = highestIndex(shiftedUnsignedValue(value));
    return highestIndex + 2;
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue);
  }

  @Override
  public FibonacciInteger readFrom(final BitInputStream bitInputStream) {
    long shiftedValue = 0;
    boolean previousBitSet = false;
    int fibonacciIndex = 0;
    while (true) {
      if (fibonacciIndex > FIBONACCI_NUMBERS.length + 1) {
        throw new IllegalArgumentException("Fibonacci value out of range.");
      }
      final boolean currentBitSet = bitInputStream.readBit().value();
      if (currentBitSet) {
        if (previousBitSet) {
          break;
        }
        if (fibonacciIndex >= FIBONACCI_NUMBERS.length) {
          throw new IllegalArgumentException("Fibonacci value out of range.");
        }
        shiftedValue += FIBONACCI_NUMBERS[fibonacciIndex];
        previousBitSet = true;
      } else {
        previousBitSet = false;
      }
      fibonacciIndex++;
    }
    return new FibonacciInteger(shiftedValue - 1);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final long shiftedValue = shiftedUnsignedValue(integralValue);
    final int highestIndex = highestIndex(shiftedValue);
    final boolean[] digitBits = new boolean[highestIndex + 1];
    long remaining = shiftedValue;
    for (int index = highestIndex; index >= 0; index--) {
      if (Long.compareUnsigned(remaining, FIBONACCI_NUMBERS[index]) >= 0) {
        digitBits[index] = true;
        remaining -= FIBONACCI_NUMBERS[index];
      }
    }
    for (int index = 0; index <= highestIndex; index++) {
      bitOutputStream.writeBit(
          digitBits[index] ? org.dcp.entities.bit.Bit.TRUE : org.dcp.entities.bit.Bit.FALSE);
    }
    bitOutputStream.writeBit(org.dcp.entities.bit.Bit.TRUE);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof FibonacciInteger) {
      return ((FibonacciInteger) other).value() == this.value();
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

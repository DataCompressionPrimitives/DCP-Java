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
import org.dcp.util.EntropyUtil;

/**
 * Block Taboo coded unsigned integer.
 *
 * <p>The taboo pattern is an {@code n}-bit chunk that terminates a code and never appears as a
 * digit. Digits are encoded in base {@code 2^n - 1}, skipping the taboo chunk value. Zero is
 * encoded as just the taboo pattern. For a 1-bit taboo pattern, encoding reduces to unary coding.
 */
public class TabooInteger implements BitStreamSerializable<TabooInteger> {
  private final long integralValue;
  private final UnsignedInteger tabooPattern;

  public TabooInteger(final long integralValue, final UnsignedInteger tabooPattern) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (tabooPattern == null) {
      throw new IllegalArgumentException("Taboo pattern must not be null.");
    }
    if (tabooPattern.getSizeInBits() < 1) {
      throw new IllegalArgumentException(
          String.format(
              "Taboo pattern must have at least one bit. Size: %d", tabooPattern.getSizeInBits()));
    }
    this.integralValue = integralValue;
    this.tabooPattern = tabooPattern;
  }

  public TabooInteger(final long integralValue, final long base) {
    this(integralValue, new UnsignedInteger(base, EntropyUtil.findSizeOfBitsToHold(base)));
  }

  public TabooInteger(final long integralValue) {
    this(integralValue, 2);
  }

  public long value() {
    return integralValue;
  }

  public UnsignedInteger getTabooPattern() {
    return tabooPattern;
  }

  private long baseValue() {
    return (1L << tabooPattern.getSizeInBits()) - 1;
  }

  /**
   * Computes the smallest number of base-{@code base} digits that can hold {@code integralValue}
   * using the block taboo numbering (offset by sum of base powers).
   */
  private int numberOfDigits() {
    if (integralValue == 0) {
      return 0;
    }
    final long base = baseValue();
    long baseVal = 1; // sum_{i=0}^{0} base^i
    long nextPow = base; // base^1
    int digits = 1;
    while (true) {
      if (nextPow > Long.MAX_VALUE - baseVal || integralValue < baseVal + nextPow) {
        break;
      }
      baseVal = Math.addExact(baseVal, nextPow);
      digits++;
      if (nextPow > Long.MAX_VALUE / base) {
        break;
      }
      nextPow = Math.multiplyExact(nextPow, base);
    }
    return digits;
  }

  public long getSizeInBits() {
    final int n = tabooPattern.getSizeInBits();
    if (integralValue == 0) {
      return n;
    }
    if (n == 1) {
      return Math.addExact(integralValue, 1);
    }
    final int digits = numberOfDigits();
    return (long) Math.multiplyExact(digits + 1, n);
  }

  @Override
  public TabooInteger readFrom(final BitInputStream bitInputStream) {
    final int n = tabooPattern.getSizeInBits();
    final long taboo = tabooPattern.value();
    if (n == 1) {
      long count = 0;
      while (bitInputStream.readBit().intValue() != taboo) {
        count = Math.addExact(count, 1);
      }
      return new TabooInteger(count, tabooPattern);
    }

    final long base = baseValue();
    long value = 0;
    long baseVal = 0;
    long power = 1;
    while (true) {
      final long chunk = new UnsignedInteger(n).readFrom(bitInputStream).value();
      if (chunk == taboo) {
        break;
      }
      final long digit = (chunk > taboo) ? chunk - 1 : chunk;
      try {
        value = Math.addExact(Math.multiplyExact(value, base), digit);
        baseVal = Math.addExact(baseVal, power);
      } catch (ArithmeticException arithmeticException) {
        throw new IllegalArgumentException("Value too large to decode.", arithmeticException);
      }
      try {
        power = Math.multiplyExact(power, base);
      } catch (ArithmeticException arithmeticException) {
        power = Long.MAX_VALUE;
      }
    }
    try {
      return new TabooInteger(Math.addExact(value, baseVal), tabooPattern);
    } catch (ArithmeticException arithmeticException) {
      throw new IllegalArgumentException("Value too large to decode.", arithmeticException);
    }
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    final int n = tabooPattern.getSizeInBits();
    final long taboo = tabooPattern.value();
    if (n == 1) {
      final boolean forbiddenBit = (taboo == 1);
      for (long i = 0; i < integralValue; i++) {
        bitOutputStream.writeBit(Bit.valueOf(!forbiddenBit));
      }
      bitOutputStream.writeBit(Bit.valueOf(forbiddenBit));
      return;
    }
    if (integralValue == 0) {
      tabooPattern.writeTo(bitOutputStream);
      return;
    }

    final long base = baseValue();
    final int digits = numberOfDigits();
    long baseVal = 1;
    long nextPow = base;
    for (int i = 1; i < digits; i++) {
      baseVal += nextPow;
      if (i + 1 < digits) {
        nextPow *= base;
      }
    }

    long remaining = integralValue - baseVal;
    final long[] digitValues = new long[digits];
    for (int i = 0; i < digits; i++) {
      digitValues[i] = remaining % base;
      remaining /= base;
    }
    for (int i = digits - 1; i >= 0; i--) {
      long code = digitValues[i];
      if (code >= taboo) {
        code++;
      }
      new UnsignedInteger(code, n).writeTo(bitOutputStream);
    }
    tabooPattern.writeTo(bitOutputStream);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof TabooInteger) {
      return ((TabooInteger) other).value() == this.value();
    } else if (other instanceof java.lang.Integer) {
      return this.value() == ((java.lang.Integer) other).intValue();
    } else if (other instanceof java.lang.Long) {
      return this.value() == ((java.lang.Long) other).longValue();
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

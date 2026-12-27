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

import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

final class GolombUtil {

  private GolombUtil() {}

  static int ceilLog2(final long divisor) {
    if (divisor < 1) {
      throw new IllegalArgumentException(
          String.format("Divisor must be >= 1. Divisor: %d", divisor));
    }
    if (divisor == 1) return 0;
    return 64 - Long.numberOfLeadingZeros(divisor - 1);
  }

  static long threshold(final int bitCount, final long divisor) {
    if (bitCount <= 0) return 0;
    if (bitCount == 63) {
      // 2^63 - divisor computed modulo 2^64; result is in [1, 2^62].
      return Long.MIN_VALUE - divisor;
    }
    return (1L << bitCount) - divisor;
  }

  static void writeTruncatedBinary(
      final BitOutputStream bitOutputStream, final long remainder, final long divisor) {
    final int bitCount = ceilLog2(divisor);
    if (bitCount == 0) return;
    final long threshold = threshold(bitCount, divisor);
    if (remainder < threshold) {
      BitUtil.writeUnsignedLong(bitOutputStream, remainder, bitCount - 1);
    } else {
      BitUtil.writeUnsignedLong(bitOutputStream, remainder + threshold, bitCount);
    }
  }

  static long readTruncatedBinary(final BitInputStream bitInputStream, final long divisor) {
    final int bitCount = ceilLog2(divisor);
    if (bitCount == 0) return 0;
    final long threshold = threshold(bitCount, divisor);
    if (threshold == 0) {
      return BitUtil.readUnsignedLong(bitInputStream, bitCount);
    }
    final long firstBits = BitUtil.readUnsignedLong(bitInputStream, bitCount - 1);
    if (firstBits < threshold) {
      return firstBits;
    }
    final long extraBit = bitInputStream.readBit().intValue();
    return ((firstBits << 1) | extraBit) - threshold;
  }

  static int truncatedBinarySizeInBits(final long remainder, final long divisor) {
    final int bitCount = ceilLog2(divisor);
    if (bitCount == 0) return 0;
    final long threshold = threshold(bitCount, divisor);
    return (remainder < threshold) ? (bitCount - 1) : bitCount;
  }

  static long checkedCombine(final long quotient, final long divisor, final long remainder) {
    try {
      return Math.addExact(Math.multiplyExact(quotient, divisor), remainder);
    } catch (ArithmeticException arithmeticException) {
      throw new IllegalArgumentException("Decoded value out of range.", arithmeticException);
    }
  }
}

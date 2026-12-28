/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.util;

/** Shared ZigZag integer mappings and square scan-order permutation. */
public final class ZigZagUtil {

  private ZigZagUtil() {}

  public static long zigzagEncode(final long value) {
    return (value << 1) ^ (value >> 63);
  }

  public static long zigzagDecode(final long encodedValue) {
    return (encodedValue >>> 1) ^ -(encodedValue & 1L);
  }

  public static int zigzagEncode(final int value) {
    return (value << 1) ^ (value >> 31);
  }

  public static int zigzagDecode(final int encodedValue) {
    return (encodedValue >>> 1) ^ -(encodedValue & 1);
  }

  /**
   * Returns the natural row-major indices of a square matrix in diagonal zigzag scan order, as used
   * by JPEG and similar block codecs.
   */
  public static int[] zigzagOrder(final int size) {
    if (size < 1) {
      throw new IllegalArgumentException("Matrix size must be positive: " + size);
    }
    final int[] order = new int[size * size];
    int position = 0;
    for (int diagonal = 0; diagonal <= 2 * (size - 1); diagonal++) {
      final int low = Math.max(0, diagonal - (size - 1));
      final int high = Math.min(diagonal, size - 1);
      if ((diagonal & 1) == 0) {
        for (int x = low; x <= high; x++) {
          final int y = diagonal - x;
          order[position++] = y * size + x;
        }
      } else {
        for (int x = high; x >= low; x--) {
          final int y = diagonal - x;
          order[position++] = y * size + x;
        }
      }
    }
    return order;
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.Arrays;
import org.dcp.util.ZigZagUtil;
import org.junit.Test;

public class ZigZagUtilTest {

  @Test
  public void testIntAndLongRoundTripBoundaries() {
    final int[] ints = {0, -1, 1, -2, 2, Integer.MIN_VALUE, Integer.MAX_VALUE, -123456, 654321};
    for (final int value : ints) {
      assertEquals(value, ZigZagUtil.zigzagDecode(ZigZagUtil.zigzagEncode(value)));
    }
    final long[] longs = {
      0L, -1L, 1L, Long.MIN_VALUE, Long.MAX_VALUE, -1234567890123L, 9876543210987L
    };
    for (final long value : longs) {
      assertEquals(value, ZigZagUtil.zigzagDecode(ZigZagUtil.zigzagEncode(value)));
    }
    assertEquals(0, ZigZagUtil.zigzagEncode(0));
    assertEquals(1, ZigZagUtil.zigzagEncode(-1));
    assertEquals(2, ZigZagUtil.zigzagEncode(1));
  }

  @Test
  public void testZigZagOrderForSquareMatrices() {
    final int[] expectedStart = {0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5};
    final int[] order = ZigZagUtil.zigzagOrder(8);
    assertEquals(64, order.length);
    assertArrayEquals(expectedStart, Arrays.copyOf(order, expectedStart.length));
    final boolean[] seen = new boolean[64];
    for (final int index : order) {
      if (index < 0 || index >= 64 || seen[index]) {
        fail("ZigZag order must be a permutation of 0..63");
      }
      seen[index] = true;
    }
    assertArrayEquals(new int[] {0}, ZigZagUtil.zigzagOrder(1));
    assertArrayEquals(new int[] {0, 1, 2, 3}, ZigZagUtil.zigzagOrder(2));
    try {
      ZigZagUtil.zigzagOrder(0);
      fail("Should reject non-positive matrix size");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

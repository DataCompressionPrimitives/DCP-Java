/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.succinct;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.dcp.entities.succinct.RankSelectBitVector;
import org.dcp.entities.succinct.WaveletTree;
import org.junit.Test;

public class SuccinctStructuresTest {

  @Test
  public void testRankSelectAllPositions() {
    final boolean[] bits = {true, false, true, true, false, false, true, false, true};
    final RankSelectBitVector vector = new RankSelectBitVector(bits);
    assertEquals(bits.length, vector.length());
    assertEquals(5, vector.cardinality());
    int ones = 0;
    for (int position = 0; position <= bits.length; position++) {
      assertEquals(ones, vector.rank1(position));
      assertEquals(position - ones, vector.rank0(position));
      if (position < bits.length && bits[position]) ones++;
    }
    int occurrence1 = 0;
    int occurrence0 = 0;
    for (int index = 0; index < bits.length; index++) {
      if (bits[index]) {
        occurrence1++;
        assertEquals(index, vector.select1(occurrence1));
      } else {
        occurrence0++;
        assertEquals(index, vector.select0(occurrence0));
      }
    }
    try {
      vector.select1(0);
      fail("Should reject zero select occurrence");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      vector.rank1(bits.length + 1);
      fail("Should reject out-of-range rank");
    } catch (IndexOutOfBoundsException expected) {
      // Good
    }
  }

  @Test
  public void testWaveletTreeAccessRankAndRangeCount() {
    final int[] values = {1, 0, 2, 1, 3, 1, 0, 2, 4, 1, 4, 0};
    final WaveletTree tree = new WaveletTree(values);
    assertEquals(values.length, tree.size());
    assertEquals(4, tree.maxValue());
    for (int index = 0; index < values.length; index++) {
      assertEquals(values[index], tree.access(index));
    }
    for (int value = 0; value <= 4; value++) {
      for (int position = 0; position <= values.length; position++) {
        int expected = 0;
        for (int index = 0; index < position; index++) {
          if (values[index] == value) expected++;
        }
        assertEquals(expected, tree.rank(value, position));
      }
    }
    assertEquals(4, tree.rangeCount(1, 0, values.length));
    assertEquals(2, tree.rangeCount(1, 2, 8));
    assertEquals(0, tree.rank(99, values.length));
    final WaveletTree empty = new WaveletTree(new int[0]);
    assertEquals(0, empty.size());
    assertEquals(0, empty.rank(0, 0));
  }
}

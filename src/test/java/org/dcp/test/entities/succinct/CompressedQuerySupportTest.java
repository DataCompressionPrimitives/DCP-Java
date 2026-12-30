/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.succinct;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.codes.RoaringBitmap;
import org.dcp.entities.succinct.CompressedQuerySupport;
import org.dcp.entities.succinct.RankSelectBitVector;
import org.dcp.entities.succinct.WaveletTree;
import org.junit.Test;

public class CompressedQuerySupportTest {

  @Test
  public void testWaveletRangeQuantileAndEquality() {
    final WaveletTree tree = new WaveletTree(new int[] {3, 1, 4, 1, 5, 9, 2, 6});
    assertEquals(3, tree.rangeCount(1, 2, 0, 8));
    assertEquals(5, tree.rangeCount(1, 4, 0, 8));
    assertEquals(3, tree.rangeCount(2, 5, 2, 7));
    assertEquals(1, tree.quantile(0, 8, 0));
    assertEquals(2, tree.quantile(0, 8, 2));
    assertEquals(9, tree.quantile(0, 8, 7));
    assertEquals(5, tree.quantile(2, 5, 2));
    assertEquals(3, CompressedQuerySupport.rangeCount(tree, 1, 2, 0, 8));
    assertEquals(9, CompressedQuerySupport.quantile(tree, 0, 8, 7));
    assertEquals(2, CompressedQuerySupport.equalityCount(tree, 1, 0, 8));
    assertArrayEquals(new int[] {1, 3}, CompressedQuerySupport.equalityFilter(tree, 1));
    assertArrayEquals(new int[0], CompressedQuerySupport.equalityFilter(tree, 99));
    assertEquals(0, CompressedQuerySupport.rangeCount(tree, 20, 30, 0, 8));
    assertEquals(0, CompressedQuerySupport.rangeCount(tree, 0, 0, 0, 0));
    final WaveletTree empty = new WaveletTree(new int[0]);
    assertEquals(0, CompressedQuerySupport.rangeCount(empty, 0, 5, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.quantile(empty, 0, 0, 0));
    expectIllegalOrBounds(() -> tree.quantile(0, 8, -1));
    expectIllegalOrBounds(() -> tree.quantile(0, 8, 8));
    expectIllegalOrBounds(() -> tree.rangeCount(3, 2, 0, 8));
    expectIllegalOrBounds(() -> tree.rangeCount(0, 5, -1, 2));
    expectIllegalOrBounds(() -> tree.rangeCount(0, 5, 2, 9));
    expectIllegalOrBounds(() -> tree.rangeCount(0, 5, 4, 2));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCount(null, 0, 1, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.quantile(null, 0, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.equalityCount(null, 0, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.equalityFilter(null, 0));
  }

  @Test
  public void testRankSelectQueries() {
    final RankSelectBitVector vector =
        new RankSelectBitVector(new boolean[] {true, false, true, true, false, true});
    assertEquals(2, CompressedQuerySupport.rangeCountOnes(vector, 0, 3));
    assertEquals(1, CompressedQuerySupport.rangeCountZeros(vector, 0, 3));
    assertEquals(3, CompressedQuerySupport.rangeCountOnes(vector, 2, 6));
    assertEquals(1, CompressedQuerySupport.rangeCountZeros(vector, 2, 6));
    assertArrayEquals(new int[] {0, 2, 3, 5}, CompressedQuerySupport.equalityFilter(vector, true));
    assertArrayEquals(new int[] {1, 4}, CompressedQuerySupport.equalityFilter(vector, false));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCountOnes(null, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCountZeros(null, 0, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.equalityFilter(null, true));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCountOnes(vector, -1, 2));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCountOnes(vector, 2, 9));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCountZeros(vector, 4, 2));
  }

  @Test
  public void testRoaringQueries() {
    final RoaringBitmap bitmap = new RoaringBitmap();
    for (final int value : new int[] {5, 1, 9, 3, 7, 100000}) {
      bitmap.add(value);
    }
    assertEquals(3, CompressedQuerySupport.rangeCount(bitmap, 1, 5));
    assertEquals(0, CompressedQuerySupport.rangeCount(bitmap, 6, 6));
    assertEquals(1, CompressedQuerySupport.quantile(bitmap, 0));
    assertEquals(5, CompressedQuerySupport.quantile(bitmap, 2));
    assertEquals(100000, CompressedQuerySupport.quantile(bitmap, 5));
    assertTrue(CompressedQuerySupport.contains(bitmap, 9));
    assertFalse(CompressedQuerySupport.contains(bitmap, 10));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCount(null, 0, 1));
    expectIllegalOrBounds(() -> CompressedQuerySupport.rangeCount(bitmap, 5, 1));
    expectIllegalOrBounds(() -> CompressedQuerySupport.quantile(null, 0));
    expectIllegalOrBounds(() -> CompressedQuerySupport.quantile(bitmap, -1));
    expectIllegalOrBounds(() -> CompressedQuerySupport.quantile(bitmap, 6));
    expectIllegalOrBounds(() -> CompressedQuerySupport.contains(null, 0));
  }
}

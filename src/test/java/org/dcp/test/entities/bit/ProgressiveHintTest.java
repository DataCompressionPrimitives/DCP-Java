/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.bit;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.bit.ProgressiveHint;
import org.junit.Test;

public class ProgressiveHintTest {

  @Test
  public void testUnboundedDefaults() {
    final ProgressiveHint hint = new ProgressiveHint(12);
    assertEquals(12, hint.logicalUnitCount());
    assertEquals(ProgressiveHint.UNBOUNDED_BITS, hint.maxBitsToRead());
    assertEquals(ProgressiveHint.UNBOUNDED_QUALITY_LAYER, hint.maxQualityLayer());
    assertFalse(hint.hasMaxBitsToRead());
    assertFalse(hint.hasMaxQualityLayer());
    assertTrue(hint.allowsQualityLayer(100));
    assertFalse(hint.bitLimitReached(Long.MAX_VALUE - 1));
    assertEquals(ProgressiveHint.UNBOUNDED_BITS, hint.remainingBits(55));
  }

  @Test
  public void testBoundedLimitsAndBoundaries() {
    final ProgressiveHint zero = new ProgressiveHint(0, 0L, 0);
    assertEquals(0, zero.logicalUnitCount());
    assertTrue(zero.hasMaxBitsToRead());
    assertTrue(zero.hasMaxQualityLayer());
    assertTrue(zero.bitLimitReached(0));
    assertEquals(0, zero.remainingBits(0));
    assertTrue(zero.allowsQualityLayer(0));
    assertFalse(zero.allowsQualityLayer(1));

    final ProgressiveHint upper =
        new ProgressiveHint(
            Long.MAX_VALUE, (long) java.lang.Integer.MAX_VALUE, java.lang.Integer.MAX_VALUE);
    assertTrue(upper.hasMaxBitsToRead());
    assertTrue(upper.hasMaxQualityLayer());
    assertFalse(upper.remainingBits(0) == ProgressiveHint.UNBOUNDED_BITS);
    assertEquals((long) java.lang.Integer.MAX_VALUE, upper.maxBitsToRead());
    assertTrue(upper.allowsQualityLayer(java.lang.Integer.MAX_VALUE));
  }

  @Test
  public void testNullOptionalLimitsBecomeUnbounded() {
    final ProgressiveHint hint = new ProgressiveHint(5, null, null);
    assertFalse(hint.hasMaxBitsToRead());
    assertFalse(hint.hasMaxQualityLayer());
    assertEquals(ProgressiveHint.UNBOUNDED_BITS, hint.maxBitsToRead());
    assertEquals(ProgressiveHint.UNBOUNDED_QUALITY_LAYER, hint.maxQualityLayer());
  }

  @Test
  public void testEqualityHashAndToString() {
    final ProgressiveHint first = new ProgressiveHint(10, 20L, 3);
    final ProgressiveHint second = new ProgressiveHint(10, 20L, 3);
    final ProgressiveHint different = new ProgressiveHint(10, 21L, 3);
    assertEquals(first, first);
    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertNotEquals(first, different);
    assertNotEquals(first, null);
    assertNotEquals(first, "hint");
    assertTrue(first.toString().contains("logicalUnitCount=10"));
  }

  @Test
  public void testInvalidArguments() {
    expectIllegal(() -> new ProgressiveHint(-1));
    expectIllegal(() -> new ProgressiveHint(1, -1L, null));
    expectIllegal(() -> new ProgressiveHint(1, null, -1));
    final ProgressiveHint hint = new ProgressiveHint(1, 5L, 1);
    expectIllegal(() -> hint.allowsQualityLayer(-1));
    expectIllegal(() -> hint.bitLimitReached(-1));
    expectIllegal(() -> hint.remainingBits(-1));
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.graphics;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.graphics.BlendshapeMask;
import org.dcp.entities.graphics.MotionMatchingIndex;
import org.dcp.entities.graphics.SphericalHarmonicProbe;
import org.dcp.entities.specialized.XorRollbackDelta;
import org.junit.Test;

public class AnimationAndStatePrimitivesTest {

  @Test
  public void testBlendshapeMasks() {
    final int[][] groups = {{0, 1}, {2, 3, 4}};
    assertTrue(BlendshapeMask.isValid(0, groups));
    assertTrue(BlendshapeMask.isValid((1 << 0) | (1 << 4), groups));
    assertFalse(BlendshapeMask.isValid((1 << 0) | (1 << 1), groups));
    assertEquals(
        (1 << 0) | (1 << 2),
        BlendshapeMask.enforce((1 << 0) | (1 << 1) | (1 << 2) | (1 << 4), groups));
    assertEquals((1 << 0) | (1 << 2), BlendshapeMask.combine(1 << 0, (1 << 1) | (1 << 2), groups));
    expectIllegal(() -> BlendshapeMask.isValid(-1, groups));
    expectIllegal(() -> BlendshapeMask.isValid(0, null));
    expectIllegal(() -> BlendshapeMask.isValid(0, new int[][] {null}));
    expectIllegal(() -> BlendshapeMask.isValid(0, new int[][] {{}}));
    expectIllegal(() -> BlendshapeMask.isValid(0, new int[][] {{-1}}));
    expectIllegal(() -> BlendshapeMask.isValid(0, new int[][] {{31}}));
    expectIllegal(() -> BlendshapeMask.isValid(0, new int[][] {{1, 1}}));
    expectIllegal(() -> BlendshapeMask.combine(-1, 0, groups));
    expectIllegal(() -> BlendshapeMask.combine(0, -1, groups));
  }

  @Test
  public void testXorRollbackDelta() {
    final byte[] base = {1, 2, 3, 4};
    final byte[] current = {1, 9, 3, 8};
    final byte[] delta = XorRollbackDelta.delta(base, current);
    assertArrayEquals(current, XorRollbackDelta.apply(base, delta));
    assertArrayEquals(base, XorRollbackDelta.apply(current, delta));
    assertArrayEquals(new byte[0], XorRollbackDelta.delta(new byte[0], new byte[0]));
    expectIllegal(() -> XorRollbackDelta.delta(null, base));
    expectIllegal(() -> XorRollbackDelta.delta(base, null));
    expectIllegal(() -> XorRollbackDelta.delta(base, new byte[2]));
    expectIllegal(() -> XorRollbackDelta.apply(base, null));
    expectIllegal(() -> XorRollbackDelta.apply(null, base));
    expectIllegal(() -> XorRollbackDelta.apply(base, new byte[3]));
  }

  @Test
  public void testMotionMatchingIndex() {
    final MotionMatchingIndex index =
        new MotionMatchingIndex(
            new float[][] {{0.0f, 0.0f}, {1.0f, 0.0f}, {4.0f, 5.0f}, {1.0f, 1.0f}});
    assertEquals(4, index.size());
    assertEquals(2, index.dimensions());
    final MotionMatchingIndex.Match nearest = index.findNearest(new float[] {0.9f, 0.1f});
    assertEquals(1, nearest.index());
    assertEquals(Math.sqrt(0.02), nearest.distance(), 1.0e-6);
    final MotionMatchingIndex.Match tie = index.findNearest(new float[] {0.5f, 0.0f});
    assertEquals(0, tie.index());
    expectIllegal(() -> new MotionMatchingIndex(null));
    expectIllegal(() -> new MotionMatchingIndex(new float[0][]));
    expectIllegal(() -> new MotionMatchingIndex(new float[][] {{}}));
    expectIllegal(() -> new MotionMatchingIndex(new float[][] {{1.0f}, {1.0f, 2.0f}}));
    expectIllegal(() -> new MotionMatchingIndex(new float[][] {{Float.NaN}}));
    expectIllegal(() -> index.findNearest(null));
    expectIllegal(() -> index.findNearest(new float[] {1.0f}));
    expectIllegal(() -> index.findNearest(new float[] {Float.NaN, 0.0f}));
  }

  @Test
  public void testSphericalHarmonicProbe() {
    final float[] dc = {1.0f, 0, 0, 0, 0, 0, 0, 0, 0};
    final SphericalHarmonicProbe constantProbe = new SphericalHarmonicProbe(dc);
    assertEquals(0.28209479177387814, constantProbe.evaluate(0.0f, 0.0f, 1.0f), 1.0e-12);
    final float[] directional = {0, 0, 0, 1.0f, 0, 0, 0, 0, 0};
    final SphericalHarmonicProbe probe = new SphericalHarmonicProbe(directional);
    final double alongX = probe.evaluate(1.0f, 0.0f, 0.0f);
    final double opposite = probe.evaluate(-1.0f, 0.0f, 0.0f);
    assertEquals(-alongX, opposite, 1.0e-12);
    assertTrue(alongX > 0.0);
    expectIllegal(() -> new SphericalHarmonicProbe(null));
    expectIllegal(() -> new SphericalHarmonicProbe(new float[8]));
    expectIllegal(
        () -> new SphericalHarmonicProbe(new float[] {Float.NaN, 0, 0, 0, 0, 0, 0, 0, 0}));
    expectIllegal(() -> probe.evaluate(Float.NaN, 0.0f, 0.0f));
    expectIllegal(() -> probe.evaluate(0.0f, 0.0f, 0.0f));
    final float[] copy = constantProbe.coefficients();
    copy[0] = 99;
    assertEquals(1.0f, constantProbe.coefficients()[0], 0.0f);
  }
}

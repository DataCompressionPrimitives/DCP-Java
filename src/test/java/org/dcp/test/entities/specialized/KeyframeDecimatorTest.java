/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.specialized;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.specialized.KeyframeDecimator;
import org.junit.Test;

public class KeyframeDecimatorTest {

  @Test
  public void testErrorBoundedDecimationAndReconstruction() {
    final double[] times = {0, 1, 2, 3, 4, 5};
    final double[][] linear = {{0}, {1}, {2}, {3}, {4}, {5}};
    final int[] linearKeys = KeyframeDecimator.selectKeyframes(times, linear, 0.0);
    assertArrayEquals(new int[] {0, 5}, linearKeys);
    final double[][] linearRestored = KeyframeDecimator.reconstruct(times, linear, linearKeys);
    for (int index = 0; index < times.length; index++) {
      assertEquals(linear[index][0], linearRestored[index][0], 1.0e-12);
    }
    final double[][] curved = {{0, 0}, {1, 1}, {2, 2}, {3, 10}, {4, 4}, {5, 5}};
    final int[] curvedKeys = KeyframeDecimator.selectKeyframes(times, curved, 0.5);
    assertTrue(curvedKeys.length >= 2);
    assertEquals(0, curvedKeys[0]);
    assertEquals(5, curvedKeys[curvedKeys.length - 1]);
    final double[][] restored = KeyframeDecimator.reconstruct(times, curved, curvedKeys);
    for (int index = 0; index < times.length; index++) {
      double squared = 0.0;
      for (int dimension = 0; dimension < 2; dimension++) {
        final double error = curved[index][dimension] - restored[index][dimension];
        squared += error * error;
      }
      assertTrue(Math.sqrt(squared) <= 0.5 + 1.0e-9);
    }
    assertEquals(0, KeyframeDecimator.selectKeyframes(new double[0], new double[0][], 0.1).length);
    final int[] single =
        KeyframeDecimator.selectKeyframes(new double[] {0}, new double[][] {{1, 2}}, 0.1);
    assertArrayEquals(new int[] {0}, single);
    assertArrayEquals(
        new double[][] {{1, 2}},
        KeyframeDecimator.reconstruct(new double[] {0}, new double[][] {{1, 2}}, single));
  }

  @Test
  public void testValidation() {
    expectIllegal(() -> KeyframeDecimator.selectKeyframes(null, new double[0][], 0.1));
    expectIllegal(() -> KeyframeDecimator.selectKeyframes(new double[0], null, 0.1));
    expectIllegal(
        () -> KeyframeDecimator.selectKeyframes(new double[] {0, 1}, new double[0][], 0.1));
    expectIllegal(
        () ->
            KeyframeDecimator.selectKeyframes(
                new double[] {0, 1}, new double[][] {{1}, {2}}, -0.1));
    expectIllegal(
        () ->
            KeyframeDecimator.selectKeyframes(
                new double[] {0, 1}, new double[][] {{1}, {2}}, Double.NaN));
    expectIllegal(
        () ->
            KeyframeDecimator.selectKeyframes(new double[] {1, 0}, new double[][] {{1}, {2}}, 0.1));
    expectIllegal(
        () -> KeyframeDecimator.selectKeyframes(new double[] {0}, new double[][] {null}, 0.1));
    expectIllegal(
        () ->
            KeyframeDecimator.selectKeyframes(new double[] {0}, new double[][] {{1, 2}, {3}}, 0.1));
    expectIllegal(() -> KeyframeDecimator.reconstruct(null, new double[0][], new int[0]));
    expectIllegal(
        () ->
            KeyframeDecimator.reconstruct(
                new double[] {0, 1}, new double[][] {{1}, {2}}, new int[0]));
    expectIllegal(
        () ->
            KeyframeDecimator.reconstruct(
                new double[] {0, 1}, new double[][] {{1}, {2}}, new int[] {0, 2}));
    expectIllegal(
        () ->
            KeyframeDecimator.reconstruct(
                new double[] {0, 1}, new double[][] {{1}, {2}}, new int[] {1, 0}));
  }
}

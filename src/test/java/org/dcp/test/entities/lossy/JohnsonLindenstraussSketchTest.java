/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.lossy;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.lossy.JohnsonLindenstraussSketch;
import org.junit.Test;

public class JohnsonLindenstraussSketchTest {

  @Test
  public void testDeterminismDimensionsAndNormApproximation() {
    final double[] vector = new double[128];
    for (int index = 0; index < vector.length; index++) {
      vector[index] = Math.sin(index * 0.37) + (index % 5) * 0.1;
    }
    final double[] first = JohnsonLindenstraussSketch.sketch(vector, 64, 2, 12345L);
    final double[] second = JohnsonLindenstraussSketch.sketch(vector, 64, 2, 12345L);
    final double[] different = JohnsonLindenstraussSketch.sketch(vector, 64, 2, 54321L);
    assertArrayEquals(first, second, 0.0);
    assertFalse(java.util.Arrays.equals(first, different));
    assertEquals(64, first.length);
    final double originalNorm = norm(vector);
    final double sketchNorm = norm(first);
    assertTrue(
        String.format("Sketch norm ratio out of bounds: %f", sketchNorm / originalNorm),
        sketchNorm / originalNorm > 0.5 && sketchNorm / originalNorm < 2.0);
    assertEquals(32, JohnsonLindenstraussSketch.sketch(vector, 32).length);
    final float[] floats = new float[32];
    for (int index = 0; index < floats.length; index++) floats[index] = (float) vector[index];
    final float[] floatSketch = JohnsonLindenstraussSketch.sketch(floats, 16, 3, 7L);
    assertEquals(16, floatSketch.length);
    assertArrayEquals(floatSketch, JohnsonLindenstraussSketch.sketch(floats, 16, 3, 7L), 0.0f);
  }

  @Test
  public void testZeroVectorAndValidation() {
    assertArrayEquals(
        new double[8], JohnsonLindenstraussSketch.sketch(new double[10], 8, 2, 1L), 0.0);
    assertArrayEquals(
        new float[8], JohnsonLindenstraussSketch.sketch(new float[10], 8, 2, 1L), 0.0f);
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch((double[]) null, 8));
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch((float[]) null, 8));
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch(new double[1], 0));
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch(new float[1], 0));
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch(new double[1], 8, 0));
    expectIllegal(() -> JohnsonLindenstraussSketch.sketch(new float[1], 8, 0));
  }

  private static double norm(final double[] vector) {
    double sum = 0.0;
    for (final double value : vector) sum += value * value;
    return Math.sqrt(sum);
  }
}

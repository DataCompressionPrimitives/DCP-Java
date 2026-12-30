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
import static org.junit.Assert.assertTrue;

import org.dcp.entities.lossy.OrthogonalBlockFloatCodec;
import org.junit.Test;

public class OrthogonalBlockFloatCodecTest {

  @Test
  public void testErrorBoundAndBoundaryLengths() {
    final float[] values = new float[100];
    for (int index = 0; index < values.length; index++) {
      values[index] = (float) (Math.sin(index * 0.21) * 7.0 + Math.cos(index * 0.07) * 2.0);
    }
    final double epsilon = 0.05;
    for (final int blockSize : new int[] {1, 4, 8, 16, 32}) {
      final OrthogonalBlockFloatCodec.Hint hint =
          new OrthogonalBlockFloatCodec.Hint(blockSize, epsilon);
      final OrthogonalBlockFloatCodec.Result result =
          OrthogonalBlockFloatCodec.compress(values, hint);
      assertEquals(values.length, result.valueCount());
      assertEquals(blockSize, result.blockSize());
      assertEquals(epsilon, result.maxAbsoluteError(), 0.0);
      assertEquals((values.length + blockSize - 1) / blockSize, result.blockCount());
      assertEquals(hint.stepSize(), result.stepSize(), 0.0);
      final float[] restored = OrthogonalBlockFloatCodec.decompress(result);
      assertEquals(values.length, restored.length);
      double maxError = 0.0;
      for (int index = 0; index < values.length; index++) {
        maxError = Math.max(maxError, Math.abs(values[index] - restored[index]));
      }
      assertTrue(
          "Error bound exceeded for block " + blockSize + ": " + maxError,
          maxError <= epsilon + 1.0e-4);
    }
    assertArrayEquals(
        new float[0],
        OrthogonalBlockFloatCodec.decompress(
            OrthogonalBlockFloatCodec.compress(
                new float[0], new OrthogonalBlockFloatCodec.Hint(8, 0.1))),
        0.0f);
  }

  @Test
  public void testDefensiveCopiesAndValidation() {
    final OrthogonalBlockFloatCodec.Hint hint = new OrthogonalBlockFloatCodec.Hint(4, 0.1);
    assertEquals(4, hint.blockSize());
    assertEquals(0.1, hint.maxAbsoluteError(), 0.0);
    final OrthogonalBlockFloatCodec.Result result =
        OrthogonalBlockFloatCodec.compress(new float[] {1.0f, 2.0f, 3.0f}, hint);
    final int[] coefficients = result.coefficients();
    final int first = result.coefficients()[0];
    coefficients[0] = 123456;
    assertEquals(first, result.coefficients()[0]);
    expectIllegal(() -> new OrthogonalBlockFloatCodec.Hint(0, 0.1));
    expectIllegal(() -> new OrthogonalBlockFloatCodec.Hint(4, 0.0));
    expectIllegal(() -> new OrthogonalBlockFloatCodec.Hint(4, Double.NaN));
    expectIllegal(() -> new OrthogonalBlockFloatCodec.Hint(4, Double.POSITIVE_INFINITY));
    expectIllegal(() -> OrthogonalBlockFloatCodec.compress(null, hint));
    expectIllegal(() -> OrthogonalBlockFloatCodec.compress(new float[0], null));
    expectIllegal(() -> OrthogonalBlockFloatCodec.decompress(null));
    expectIllegal(() -> OrthogonalBlockFloatCodec.compress(new float[] {Float.NaN}, hint));
  }
}

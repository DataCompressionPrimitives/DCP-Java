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

import org.dcp.entities.lossy.GroupWiseQuantizer;
import org.junit.Test;

public class GroupWiseQuantizerTest {

  @Test
  public void testInt4Int3AndNf4Quantization() {
    final float[] values = {1.0f, -2.0f, 0.5f, 9.5f, 3.0f, -0.25f, 0.0f, 21.0f, -0.5f};
    for (final GroupWiseQuantizer.Format format : GroupWiseQuantizer.Format.values()) {
      final GroupWiseQuantizer.Quantized quantized =
          GroupWiseQuantizer.quantize(values, 4, format, 1);
      assertEquals(values.length, quantized.valueCount());
      assertEquals(4, quantized.groupSize());
      assertEquals(format, quantized.format());
      assertEquals(1, quantized.outlierLimit());
      assertEquals(3, quantized.groupCount());
      final float[] restored = GroupWiseQuantizer.dequantize(quantized);
      assertEquals(values.length, restored.length);
      for (int group = 0; group < quantized.groupCount(); group++) {
        final int start = group * 4;
        final int end = Math.min(values.length, start + 4);
        final float scale = quantized.scales()[group];
        final int[] outlierIndices = quantized.outlierIndices();
        final float[] outlierValues = quantized.outlierValues();
        for (int entry = 0; entry < quantized.outlierCounts()[group]; entry++) {
          assertEquals(outlierValues[start + entry], restored[outlierIndices[start + entry]], 0.0f);
        }
        if (format == GroupWiseQuantizer.Format.NF4) {
          final float maximum = maximumMagnitude(values, start, end);
          for (int index = start; index < end; index++) {
            if (isOutlier(outlierIndices, quantized.outlierCounts()[group], start, index)) {
              continue;
            }
            assertTrue(
                "NF4 error bound",
                Math.abs(values[index] - restored[index]) <= maximum * 0.35f + 1.0e-5f);
          }
        } else {
          for (int index = start; index < end; index++) {
            if (isOutlier(outlierIndices, quantized.outlierCounts()[group], start, index)) {
              continue;
            }
            assertTrue(
                "Uniform quantization error bound",
                Math.abs(values[index] - restored[index]) <= scale * 0.5f + 1.0e-5f);
          }
        }
      }
    }
  }

  @Test
  public void testEmptySingleZeroAndAllOutliers() {
    for (final GroupWiseQuantizer.Format format : GroupWiseQuantizer.Format.values()) {
      final GroupWiseQuantizer.Quantized empty =
          GroupWiseQuantizer.quantize(new float[0], 4, format, 1);
      assertEquals(0, empty.groupCount());
      assertEquals(0, GroupWiseQuantizer.dequantize(empty).length);
      final GroupWiseQuantizer.Quantized single =
          GroupWiseQuantizer.quantize(new float[] {3.25f}, 4, format, 0);
      assertEquals(1, single.groupCount());
      assertEquals(1, GroupWiseQuantizer.dequantize(single).length);
      final GroupWiseQuantizer.Quantized zeros =
          GroupWiseQuantizer.quantize(new float[] {0.0f, 0.0f, 0.0f}, 2, format, 1);
      assertArrayEquals(new float[] {0.0f, 0.0f, 0.0f}, GroupWiseQuantizer.dequantize(zeros), 0.0f);
      final GroupWiseQuantizer.Quantized allOutliers =
          GroupWiseQuantizer.quantize(new float[] {1.0f, -5.0f}, 2, format, 5);
      assertEquals(2, allOutliers.outlierCounts()[0]);
      assertArrayEquals(
          new float[] {1.0f, -5.0f}, GroupWiseQuantizer.dequantize(allOutliers), 0.0f);
    }
  }

  @Test
  public void testDefensiveCopiesAndValidation() {
    final GroupWiseQuantizer.Quantized quantized =
        GroupWiseQuantizer.quantize(new float[] {1.0f, 9.0f}, 2, GroupWiseQuantizer.Format.INT4, 1);
    final float[] scales = quantized.scales();
    final float originalScale = quantized.scales()[0];
    scales[0] = 99.0f;
    assertEquals(originalScale, quantized.scales()[0], 0.0f);
    assertTrue(quantized.scales()[0] != 99.0f);
    final byte[] codes = quantized.codes();
    final byte originalCode = quantized.codes()[0];
    codes[0] = 42;
    assertEquals(originalCode, quantized.codes()[0]);
    final int[] outlierIndices = quantized.outlierIndices();
    final int originalOutlier = quantized.outlierIndices()[0];
    outlierIndices[0] = 77;
    assertEquals(originalOutlier, quantized.outlierIndices()[0]);
    expectIllegal(() -> GroupWiseQuantizer.quantize(null, 2, GroupWiseQuantizer.Format.INT4, 0));
    expectIllegal(
        () -> GroupWiseQuantizer.quantize(new float[1], 0, GroupWiseQuantizer.Format.INT4, 0));
    expectIllegal(() -> GroupWiseQuantizer.quantize(new float[1], 2, null, 0));
    expectIllegal(
        () -> GroupWiseQuantizer.quantize(new float[1], 2, GroupWiseQuantizer.Format.INT4, -1));
    expectIllegal(() -> GroupWiseQuantizer.dequantize(null));
  }

  private static float maximumMagnitude(final float[] values, final int start, final int end) {
    float maximum = 0.0f;
    for (int index = start; index < end; index++) {
      maximum = Math.max(maximum, Math.abs(values[index]));
    }
    return maximum;
  }

  private static boolean isOutlier(
      final int[] outlierIndices, final int outlierCount, final int groupStart, final int index) {
    for (int entry = 0; entry < outlierCount; entry++) {
      if (outlierIndices[groupStart + entry] == index) return true;
    }
    return false;
  }
}

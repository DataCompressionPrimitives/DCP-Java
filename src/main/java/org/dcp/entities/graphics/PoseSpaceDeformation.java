/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** Pose-space deformation matrix blending and point transformation helpers. */
public final class PoseSpaceDeformation {

  private static final int MATRIX_ENTRIES = 16;

  private PoseSpaceDeformation() {}

  public static float[] blendMatrices(final float[][] matrices, final float[] weights) {
    if (matrices == null
        || weights == null
        || matrices.length == 0
        || matrices.length != weights.length) {
      throw new IllegalArgumentException(
          "Matrices and weights must be non-empty and equal length.");
    }
    final float[] blended = new float[MATRIX_ENTRIES];
    float totalWeight = 0.0f;
    for (int matrix = 0; matrix < matrices.length; matrix++) {
      if (matrices[matrix] == null || matrices[matrix].length != MATRIX_ENTRIES) {
        throw new IllegalArgumentException(
            "Pose matrices must contain " + MATRIX_ENTRIES + " entries.");
      }
      if (!Float.isFinite(weights[matrix]) || weights[matrix] < 0.0f) {
        throw new IllegalArgumentException("Pose weights must be finite and non-negative.");
      }
      totalWeight += weights[matrix];
    }
    if (totalWeight <= 0.0f) {
      throw new IllegalArgumentException("Pose weight sum must be positive.");
    }
    for (int entry = 0; entry < MATRIX_ENTRIES; entry++) {
      float sum = 0.0f;
      for (int matrix = 0; matrix < matrices.length; matrix++) {
        final float weight = weights[matrix] / totalWeight;
        if (!Float.isFinite(matrices[matrix][entry])) {
          throw new IllegalArgumentException("Pose matrix entries must be finite.");
        }
        sum += matrices[matrix][entry] * weight;
      }
      blended[entry] = sum;
    }
    return blended;
  }

  public static float[] transformPoint(
      final float[] matrix, final float x, final float y, final float z) {
    if (matrix == null || matrix.length != MATRIX_ENTRIES) {
      throw new IllegalArgumentException(
          "Pose matrix must contain " + MATRIX_ENTRIES + " entries.");
    }
    final float w = matrix[12] * x + matrix[13] * y + matrix[14] * z + matrix[15];
    if (w == 0.0f) throw new IllegalArgumentException("Point transforms to w=0.");
    return new float[] {
      (matrix[0] * x + matrix[1] * y + matrix[2] * z + matrix[3]) / w,
      (matrix[4] * x + matrix[5] * y + matrix[6] * z + matrix[7]) / w,
      (matrix[8] * x + matrix[9] * y + matrix[10] * z + matrix[11]) / w
    };
  }

  public static float[] identity() {
    return new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
  }
}

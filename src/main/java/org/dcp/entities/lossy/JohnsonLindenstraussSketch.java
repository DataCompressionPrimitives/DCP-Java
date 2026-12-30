/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.util.Mix64Util;

/**
 * Seeded sparse-sign Johnson-Lindenstrauss sketching for dimensionality reduction.
 *
 * <p>Each input coordinate is hashed deterministically to a small number of output buckets with
 * Rademacher signs and scaled by {@code 1 / sqrt(nonzeros)}, giving an unbiased low-dimensional
 * inner-product sketch. Instances are stateless; the seed controls the sparse sign matrix.
 */
public final class JohnsonLindenstraussSketch {

  private JohnsonLindenstraussSketch() {}

  public static double[] sketch(final double[] vector, final int dimensions) {
    return sketch(vector, dimensions, 2, Mix64Util.GAMMA);
  }

  public static double[] sketch(
      final double[] vector, final int dimensions, final int nonzerosPerCoordinate) {
    return sketch(vector, dimensions, nonzerosPerCoordinate, Mix64Util.GAMMA);
  }

  public static double[] sketch(
      final double[] vector,
      final int dimensions,
      final int nonzerosPerCoordinate,
      final long seed) {
    validate(vector, dimensions, nonzerosPerCoordinate);
    final double[] result = new double[dimensions];
    final double scale = 1.0 / Math.sqrt(nonzerosPerCoordinate);
    for (int index = 0; index < vector.length; index++) {
      final long value = vector[index] == 0.0 ? 0L : Double.doubleToRawLongBits(vector[index]);
      long state = Mix64Util.mix(seed ^ Mix64Util.mix(((long) index << 32) ^ value));
      for (int nonzero = 0; nonzero < nonzerosPerCoordinate; nonzero++) {
        state = Mix64Util.mix(state + Mix64Util.GAMMA + nonzero);
        final int bucket = (int) Long.remainderUnsigned(state, dimensions);
        final double sign = ((state >>> 63) & 1L) == 0L ? 1.0 : -1.0;
        result[bucket] += vector[index] * sign * scale;
      }
    }
    return result;
  }

  public static float[] sketch(final float[] vector, final int dimensions) {
    return sketch(vector, dimensions, 2, Mix64Util.GAMMA);
  }

  public static float[] sketch(
      final float[] vector, final int dimensions, final int nonzerosPerCoordinate) {
    return sketch(vector, dimensions, nonzerosPerCoordinate, Mix64Util.GAMMA);
  }

  public static float[] sketch(
      final float[] vector,
      final int dimensions,
      final int nonzerosPerCoordinate,
      final long seed) {
    if (vector == null) throw new IllegalArgumentException("Vector must not be null.");
    validateDimension(dimensions, nonzerosPerCoordinate);
    final float[] result = new float[dimensions];
    final float scale = (float) (1.0 / Math.sqrt(nonzerosPerCoordinate));
    for (int index = 0; index < vector.length; index++) {
      final long value = vector[index] == 0.0f ? 0L : Float.floatToRawIntBits(vector[index]);
      long state = Mix64Util.mix(seed ^ Mix64Util.mix(((long) index << 32) ^ value));
      for (int nonzero = 0; nonzero < nonzerosPerCoordinate; nonzero++) {
        state = Mix64Util.mix(state + Mix64Util.GAMMA + nonzero);
        final int bucket = (int) Long.remainderUnsigned(state, dimensions);
        final float sign = ((state >>> 63) & 1L) == 0L ? 1.0f : -1.0f;
        result[bucket] += vector[index] * sign * scale;
      }
    }
    return result;
  }

  private static void validate(
      final double[] vector, final int dimensions, final int nonzerosPerCoordinate) {
    if (vector == null) throw new IllegalArgumentException("Vector must not be null.");
    validateDimension(dimensions, nonzerosPerCoordinate);
  }

  private static void validateDimension(final int dimensions, final int nonzerosPerCoordinate) {
    if (dimensions <= 0) {
      throw new IllegalArgumentException(
          String.format("Sketch dimensions must be positive: %d", dimensions));
    }
    if (nonzerosPerCoordinate <= 0) {
      throw new IllegalArgumentException(
          String.format("Nonzeros per coordinate must be positive: %d", nonzerosPerCoordinate));
    }
  }
}

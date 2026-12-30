/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** Unit-quaternion spherical linear interpolation for rotation splines. */
public final class QuaternionSpline {

  private static final int COMPONENTS = 4;
  private static final double LINEAR_BLEND_THRESHOLD = 0.9995;

  private QuaternionSpline() {}

  public static float[] slerp(final float[] start, final float[] end, final double t) {
    if (start == null || end == null || start.length != COMPONENTS || end.length != COMPONENTS) {
      throw new IllegalArgumentException("Quaternions must be " + COMPONENTS + "-element arrays.");
    }
    if (!(t >= 0.0) || !(t <= 1.0)) {
      throw new IllegalArgumentException("Interpolation parameter must be in [0, 1].");
    }
    final double[] a = normalize(start);
    final double[] b = normalize(end);
    final double dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
    final double clampedDot = Math.max(-1.0, Math.min(1.0, dot));
    final double[] adjusted = clampedDot < 0.0 ? new double[] {-b[0], -b[1], -b[2], -b[3]} : b;
    final double adjacency = Math.abs(clampedDot);
    final float[] result = new float[COMPONENTS];
    if (adjacency > LINEAR_BLEND_THRESHOLD) {
      for (int index = 0; index < COMPONENTS; index++) {
        result[index] = (float) (a[index] + t * (adjusted[index] - a[index]));
      }
      return normalizeFloat(result);
    }
    final double theta = Math.acos(clampedDot);
    final double sinTheta = Math.sin(theta);
    final double weightA = Math.sin((1.0 - t) * theta) / sinTheta;
    final double weightB = Math.sin(t * theta) / sinTheta;
    for (int index = 0; index < COMPONENTS; index++) {
      result[index] = (float) (weightA * a[index] + weightB * adjusted[index]);
    }
    return normalizeFloat(result);
  }

  private static double[] normalize(final float[] quaternion) {
    double norm = 0.0;
    for (final float component : quaternion) {
      if (!Float.isFinite(component)) {
        throw new IllegalArgumentException("Quaternion components must be finite.");
      }
      norm += (double) component * component;
    }
    if (norm == 0.0) throw new IllegalArgumentException("Quaternion must have non-zero norm.");
    final double length = Math.sqrt(norm);
    final double[] normalized = new double[COMPONENTS];
    for (int index = 0; index < COMPONENTS; index++) normalized[index] = quaternion[index] / length;
    return normalized;
  }

  private static float[] normalizeFloat(final float[] quaternion) {
    final double[] normalized = normalize(quaternion);
    final float[] result = new float[COMPONENTS];
    for (int index = 0; index < COMPONENTS; index++) result[index] = (float) normalized[index];
    return result;
  }
}

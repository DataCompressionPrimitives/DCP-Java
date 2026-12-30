/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** Order-2 real spherical-harmonic lightmap probe with 9 immutable coefficients. */
public final class SphericalHarmonicProbe {

  public static final int COEFFICIENT_COUNT = 9;

  private final float[] coefficients;

  public SphericalHarmonicProbe(final float[] coefficients) {
    if (coefficients == null || coefficients.length != COEFFICIENT_COUNT) {
      throw new IllegalArgumentException("Spherical-harmonic probe requires 9 coefficients.");
    }
    for (final float coefficient : coefficients) {
      if (!Float.isFinite(coefficient)) {
        throw new IllegalArgumentException("Probe coefficients must be finite.");
      }
    }
    this.coefficients = coefficients.clone();
  }

  public float[] coefficients() {
    return coefficients.clone();
  }

  /** Evaluates irradiance along a direction; the direction is normalized internally. */
  public double evaluate(final float x, final float y, final float z) {
    if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
      throw new IllegalArgumentException("Probe direction must be finite.");
    }
    final double length = Math.sqrt((double) x * x + (double) y * y + (double) z * z);
    if (length == 0.0) {
      throw new IllegalArgumentException("Probe direction must be non-zero.");
    }
    final double nx = x / length;
    final double ny = y / length;
    final double nz = z / length;
    double value = coefficients[0] * 0.28209479177387814;
    value += coefficients[1] * 0.4886025119029199 * ny;
    value += coefficients[2] * 0.4886025119029199 * nz;
    value += coefficients[3] * 0.4886025119029199 * nx;
    value += coefficients[4] * 1.0925484305920792 * nx * ny;
    value += coefficients[5] * 1.0925484305920792 * ny * nz;
    value += coefficients[6] * 0.31539156525252005 * (3.0 * nz * nz - 1.0);
    value += coefficients[7] * 1.0925484305920792 * nx * nz;
    value += coefficients[8] * 0.5462742152960396 * (nx * nx - ny * ny);
    return value;
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.audio;

/**
 * L2-normalized factorized residual vector quantization (RVQ).
 *
 * <p>Codebooks contain unit-norm candidates; quantization selects the nearest candidate per stage
 * and subtracts it from the residual. Once no unit candidate reduces the residual error (for
 * example when the residual is zero or shorter than half a unit vector), the stage is marked with
 * {@link #SKIP} and contributes nothing. The returned reconstruction is the sum of selected stage
 * vectors, and stages are stateless reusable codebook data.
 */
public final class FactorizedRvq {

  /** Stage index indicating that the residual was small enough to leave the stage unused. */
  public static final int SKIP = -1;

  /** Immutable RVQ selection result. */
  public static final class Result {
    private final int[] indices;
    private final float[] reconstruction;

    private Result(final int[] indices, final float[] reconstruction) {
      this.indices = indices.clone();
      this.reconstruction = reconstruction.clone();
    }

    public int[] indices() {
      return indices.clone();
    }

    public float[] reconstruction() {
      return reconstruction.clone();
    }
  }

  private FactorizedRvq() {}

  public static float[] normalize(final float[] vector) {
    if (vector == null) throw new IllegalArgumentException("Vector must not be null.");
    double norm = 0.0;
    for (final float value : vector) {
      if (!Float.isFinite(value)) {
        throw new IllegalArgumentException("Vector values must be finite.");
      }
      norm += (double) value * value;
    }
    if (norm == 0.0) {
      throw new IllegalArgumentException("Vector must have non-zero norm.");
    }
    final double length = Math.sqrt(norm);
    final float[] result = new float[vector.length];
    for (int index = 0; index < vector.length; index++) {
      result[index] = (float) (vector[index] / length);
    }
    return result;
  }

  public static Result quantize(final float[] vector, final float[][][] codebooks) {
    if (vector == null) throw new IllegalArgumentException("Vector must not be null.");
    if (codebooks == null || codebooks.length == 0) {
      throw new IllegalArgumentException("Codebooks must not be null or empty.");
    }
    final int dimension = vector.length;
    if (dimension == 0) throw new IllegalArgumentException("Vector must not be empty.");
    final float[] residual = vector.clone();
    final float[] reconstruction = new float[dimension];
    final int[] indices = new int[codebooks.length];
    for (int stage = 0; stage < codebooks.length; stage++) {
      final float[][] codebook = codebooks[stage];
      if (codebook == null || codebook.length == 0) {
        throw new IllegalArgumentException("Codebook stage must not be empty.");
      }
      double residualSquared = 0.0;
      for (int axis = 0; axis < dimension; axis++) {
        residualSquared += (double) residual[axis] * residual[axis];
      }
      int best = -1;
      double bestDistance = Double.MAX_VALUE;
      for (int entry = 0; entry < codebook.length; entry++) {
        final float[] candidate = codebook[entry];
        if (candidate == null || candidate.length != dimension) {
          throw new IllegalArgumentException("Codebook entry dimension mismatch.");
        }
        double distance = 0.0;
        for (int axis = 0; axis < dimension; axis++) {
          if (!Float.isFinite(candidate[axis])) {
            throw new IllegalArgumentException("Codebook values must be finite.");
          }
          final double difference = residual[axis] - candidate[axis];
          distance += difference * difference;
        }
        if (distance < bestDistance) {
          bestDistance = distance;
          best = entry;
        }
      }
      if (bestDistance >= residualSquared) {
        indices[stage] = SKIP;
        continue;
      }
      indices[stage] = best;
      for (int axis = 0; axis < dimension; axis++) {
        residual[axis] -= codebook[best][axis];
        reconstruction[axis] += codebook[best][axis];
      }
    }
    return new Result(indices, reconstruction);
  }

  public static float[] reconstruct(final int[] indices, final float[][][] codebooks) {
    if (indices == null
        || codebooks == null
        || indices.length != codebooks.length
        || indices.length == 0) {
      throw new IllegalArgumentException("Indices and codebooks must match.");
    }
    final int dimension =
        codebooks[0] != null && codebooks[0].length > 0 && codebooks[0][0] != null
            ? codebooks[0][0].length
            : -1;
    if (dimension <= 0) throw new IllegalArgumentException("Invalid codebook dimensions.");
    final float[] reconstruction = new float[dimension];
    for (int stage = 0; stage < codebooks.length; stage++) {
      if (codebooks[stage] == null) {
        throw new IllegalArgumentException("Invalid RVQ index or entry.");
      }
      if (indices[stage] == SKIP) {
        continue;
      }
      if (indices[stage] < 0
          || indices[stage] >= codebooks[stage].length
          || codebooks[stage][indices[stage]] == null
          || codebooks[stage][indices[stage]].length != dimension) {
        throw new IllegalArgumentException("Invalid RVQ index or entry.");
      }
      for (int axis = 0; axis < dimension; axis++) {
        reconstruction[axis] += codebooks[stage][indices[stage]][axis];
      }
    }
    return reconstruction;
  }
}

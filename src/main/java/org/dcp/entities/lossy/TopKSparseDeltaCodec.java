/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

/**
 * Top-k sparse delta encoding with error feedback residual.
 *
 * <p>Selects the {@code k} largest-magnitude entries, emits their indices and exact values, and
 * exposes the remaining dense error vector for feedback into the next step. Results are immutable;
 * no mutable instance state is retained.
 */
public final class TopKSparseDeltaCodec {

  /** Immutable sparse update plus dense residual. */
  public static final class Result {
    private final int length;
    private final int[] indices;
    private final float[] values;
    private final float[] residual;

    private Result(
        final int length, final int[] indices, final float[] values, final float[] residual) {
      this.length = length;
      this.indices = indices.clone();
      this.values = values.clone();
      this.residual = residual.clone();
    }

    public int length() {
      return length;
    }

    public int[] indices() {
      return indices.clone();
    }

    public float[] values() {
      return values.clone();
    }

    public float[] residual() {
      return residual.clone();
    }
  }

  private TopKSparseDeltaCodec() {}

  public static Result encode(final float[] gradient, final int topK) {
    if (gradient == null) throw new IllegalArgumentException("Gradient must not be null.");
    if (topK < 0 || topK > gradient.length) {
      throw new IllegalArgumentException(
          String.format("Top-k out of range. k: %d Size: %d", topK, gradient.length));
    }
    final float[] residual = gradient.clone();
    final int[] indices = new int[topK];
    final float[] values = new float[topK];
    final boolean[] selected = new boolean[gradient.length];
    for (int slot = 0; slot < topK; slot++) {
      int best = -1;
      float bestAbs = 0.0f;
      for (int index = 0; index < gradient.length; index++) {
        if (selected[index]) continue;
        final float magnitude = Math.abs(gradient[index]);
        if (best < 0 || magnitude > bestAbs) {
          bestAbs = magnitude;
          best = index;
        }
      }
      if (best < 0) {
        throw new IllegalArgumentException("Top-k selection could not find an entry.");
      }
      selected[best] = true;
      indices[slot] = best;
      values[slot] = gradient[best];
      residual[best] = 0.0f;
    }
    return new Result(gradient.length, indices, values, residual);
  }

  public static float[] decode(final Result result) {
    if (result == null) throw new IllegalArgumentException("Result must not be null.");
    final float[] dense = new float[result.length];
    for (int slot = 0; slot < result.indices.length; slot++) {
      dense[result.indices[slot]] = result.values[slot];
    }
    return dense;
  }
}

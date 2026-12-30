/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** Immutable feature index for nearest-neighbour motion-matching queries. */
public final class MotionMatchingIndex {

  /** Immutable nearest-neighbour match result. */
  public static final class Match {
    private final int index;
    private final double distance;

    private Match(final int index, final double distance) {
      this.index = index;
      this.distance = distance;
    }

    public int index() {
      return index;
    }

    public double distance() {
      return distance;
    }
  }

  private final float[][] features;
  private final int dimensions;

  public MotionMatchingIndex(final float[][] features) {
    if (features == null || features.length == 0) {
      throw new IllegalArgumentException("Features must not be null or empty.");
    }
    this.dimensions = features[0].length;
    if (dimensions <= 0) {
      throw new IllegalArgumentException("Feature dimension must be positive.");
    }
    this.features = new float[features.length][dimensions];
    for (int row = 0; row < features.length; row++) {
      if (features[row] == null || features[row].length != dimensions) {
        throw new IllegalArgumentException("Feature rows must have equal dimensions.");
      }
      for (int column = 0; column < dimensions; column++) {
        if (!Float.isFinite(features[row][column])) {
          throw new IllegalArgumentException("Feature values must be finite.");
        }
        this.features[row][column] = features[row][column];
      }
    }
  }

  public int size() {
    return features.length;
  }

  public int dimensions() {
    return dimensions;
  }

  public Match findNearest(final float[] query) {
    if (query == null || query.length != dimensions) {
      throw new IllegalArgumentException("Query must match the feature dimension.");
    }
    for (final float value : query) {
      if (!Float.isFinite(value)) {
        throw new IllegalArgumentException("Query values must be finite.");
      }
    }
    int best = 0;
    double bestDistance = distance(features[0], query);
    for (int row = 1; row < features.length; row++) {
      final double candidate = distance(features[row], query);
      if (candidate < bestDistance) {
        bestDistance = candidate;
        best = row;
      }
    }
    return new Match(best, bestDistance);
  }

  private static double distance(final float[] a, final float[] b) {
    double squared = 0.0;
    for (int index = 0; index < a.length; index++) {
      final double difference = (double) a[index] - (double) b[index];
      squared += difference * difference;
    }
    return Math.sqrt(squared);
  }
}

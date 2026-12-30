/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

import java.util.ArrayList;
import java.util.List;

/**
 * Error-bounded keyframe decimation for scalar or vector animation samples.
 *
 * <p>Keeps the first and last samples and greedily chooses the farthest later sample whose linear
 * interpolation keeps every intermediate sample within the supplied Euclidean error bound.
 */
public final class KeyframeDecimator {

  private KeyframeDecimator() {}

  public static int[] selectKeyframes(
      final double[] times, final double[][] values, final double maxError) {
    validate(times, values, maxError);
    if (times.length == 0) return new int[0];
    final List<Integer> kept = new ArrayList<>();
    kept.add(0);
    int anchor = 0;
    while (anchor < times.length - 1) {
      int farthest = anchor + 1;
      for (int candidate = anchor + 2; candidate < times.length; candidate++) {
        if (withinError(times, values, anchor, candidate, maxError)) {
          farthest = candidate;
        } else {
          break;
        }
      }
      kept.add(farthest);
      anchor = farthest;
    }
    final int[] indices = new int[kept.size()];
    for (int index = 0; index < indices.length; index++) indices[index] = kept.get(index);
    return indices;
  }

  public static double[][] reconstruct(
      final double[] times, final double[][] values, final int[] keyframes) {
    if (times == null || values == null || keyframes == null) {
      throw new IllegalArgumentException("Times, values and keyframes must not be null.");
    }
    validate(times, values, 0.0);
    if (keyframes.length == 0) {
      if (times.length != 0) throw new IllegalArgumentException("Keyframes must not be empty.");
      return new double[0][];
    }
    for (int index = 0; index < keyframes.length; index++) {
      if (keyframes[index] < 0
          || keyframes[index] >= times.length
          || (index > 0 && keyframes[index] <= keyframes[index - 1])) {
        throw new IllegalArgumentException("Keyframe indices must be increasing and valid.");
      }
    }
    final double[][] result = new double[times.length][];
    int segment = 0;
    for (int sample = 0; sample < times.length; sample++) {
      while (segment + 2 < keyframes.length && keyframes[segment + 1] < sample) {
        segment++;
      }
      final int left = keyframes[segment];
      final int right = keyframes[Math.min(segment + 1, keyframes.length - 1)];
      if (left == right || sample == left) {
        result[sample] = values[left].clone();
      } else if (sample == right) {
        result[sample] = values[right].clone();
      } else {
        final double alpha = (times[sample] - times[left]) / (times[right] - times[left]);
        result[sample] = new double[values[left].length];
        for (int dimension = 0; dimension < values[left].length; dimension++) {
          result[sample][dimension] =
              values[left][dimension]
                  + alpha * (values[right][dimension] - values[left][dimension]);
        }
      }
    }
    return result;
  }

  private static boolean withinError(
      final double[] times,
      final double[][] values,
      final int left,
      final int right,
      final double maxError) {
    final double duration = times[right] - times[left];
    for (int sample = left + 1; sample < right; sample++) {
      final double alpha = (times[sample] - times[left]) / duration;
      double squared = 0.0;
      for (int dimension = 0; dimension < values[left].length; dimension++) {
        final double interpolated =
            values[left][dimension] + alpha * (values[right][dimension] - values[left][dimension]);
        final double error = values[sample][dimension] - interpolated;
        squared += error * error;
      }
      if (Math.sqrt(squared) > maxError) return false;
    }
    return true;
  }

  private static void validate(
      final double[] times, final double[][] values, final double maxError) {
    if (times == null || values == null) {
      throw new IllegalArgumentException("Times and values must not be null.");
    }
    if (times.length != values.length) {
      throw new IllegalArgumentException("Times and values must have equal lengths.");
    }
    if (!(maxError >= 0.0) || Double.isInfinite(maxError)) {
      throw new IllegalArgumentException("Max error must be non-negative and finite.");
    }
    if (values.length == 0) return;
    if (values[0] == null) throw new IllegalArgumentException("Value rows must not be null.");
    final int dimensions = values[0].length;
    for (int index = 0; index < times.length; index++) {
      if (index > 0 && !(times[index] > times[index - 1])) {
        throw new IllegalArgumentException("Times must be strictly increasing.");
      }
      if (values[index] == null || values[index].length != dimensions) {
        throw new IllegalArgumentException("Value rows must have equal dimensions.");
      }
    }
  }
}

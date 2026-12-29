/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Perceptual frequency weights and masking-threshold hooks for lossy quantizers. */
public final class PerceptualWeights {

  private final double[] weights;

  public PerceptualWeights(final double[] weights) {
    if (weights == null || weights.length == 0) {
      throw new IllegalArgumentException("Weights must not be null or empty.");
    }
    this.weights = new double[weights.length];
    for (int index = 0; index < weights.length; index++) {
      if (!(weights[index] > 0.0)
          || Double.isInfinite(weights[index])
          || Double.isNaN(weights[index])) {
        throw new IllegalArgumentException("Perceptual weights must be positive and finite.");
      }
      this.weights[index] = weights[index];
    }
  }

  public static PerceptualWeights linear(
      final int binCount, final double lowFrequencyWeight, final double highFrequencyWeight) {
    if (binCount < 1) throw new IllegalArgumentException("Bin count must be positive.");
    if (!(lowFrequencyWeight > 0.0)
        || !(highFrequencyWeight > 0.0)
        || Double.isInfinite(lowFrequencyWeight)
        || Double.isInfinite(highFrequencyWeight)) {
      throw new IllegalArgumentException("Endpoint weights must be positive and finite.");
    }
    final double[] weights = new double[binCount];
    for (int bin = 0; bin < binCount; bin++) {
      final double fraction = binCount == 1 ? 0.0 : (double) bin / (binCount - 1);
      weights[bin] = lowFrequencyWeight + fraction * (highFrequencyWeight - lowFrequencyWeight);
    }
    return new PerceptualWeights(weights);
  }

  public int size() {
    return weights.length;
  }

  public double weight(final int bin) {
    if (bin < 0 || bin >= weights.length) {
      throw new IndexOutOfBoundsException(String.format("Perceptual bin out of range: %d", bin));
    }
    return weights[bin];
  }

  public double maskingThreshold(final int bin, final double baseThreshold) {
    return baseThreshold / weight(bin);
  }

  public double[] apply(final double[] coefficients) {
    if (coefficients == null) throw new IllegalArgumentException("Coefficients must not be null.");
    if (coefficients.length != weights.length) {
      throw new IllegalArgumentException("Coefficient count does not match perceptual weights.");
    }
    final double[] result = new double[coefficients.length];
    for (int index = 0; index < coefficients.length; index++) {
      result[index] = coefficients[index] * weights[index];
    }
    return result;
  }

  public double[] inverse(final double[] weightedCoefficients) {
    if (weightedCoefficients == null) {
      throw new IllegalArgumentException("Coefficients must not be null.");
    }
    if (weightedCoefficients.length != weights.length) {
      throw new IllegalArgumentException("Coefficient count does not match perceptual weights.");
    }
    final double[] result = new double[weightedCoefficients.length];
    for (int index = 0; index < weightedCoefficients.length; index++) {
      result[index] = weightedCoefficients[index] / weights[index];
    }
    return result;
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

/** Shared reconstruction quality metrics used by runnable coding examples. */
public final class ExampleMetrics {

  private ExampleMetrics() {}

  public static double psnr(final int[] original, final int[] reconstructed) {
    if (original == null || reconstructed == null) {
      throw new IllegalArgumentException("Image arrays must not be null.");
    }
    validateSameLength(original.length, reconstructed.length, "Image sizes must match.");
    double error = 0.0;
    for (int index = 0; index < original.length; index++) {
      final double difference = original[index] - reconstructed[index];
      error += difference * difference;
    }
    final double meanSquaredError = error / original.length;
    return meanSquaredError == 0.0
        ? Double.POSITIVE_INFINITY
        : 10.0 * Math.log10((255.0 * 255.0) / meanSquaredError);
  }

  public static double snr(final short[] original, final short[] reconstructed) {
    if (original == null || reconstructed == null) {
      throw new IllegalArgumentException("Audio arrays must not be null.");
    }
    validateSameLength(original.length, reconstructed.length, "Audio sizes must match.");
    double signal = 0.0;
    double noise = 0.0;
    for (int index = 0; index < original.length; index++) {
      signal += (double) original[index] * original[index];
      final double difference = original[index] - reconstructed[index];
      noise += difference * difference;
    }
    return noise == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10(signal / noise);
  }

  public static double relativeError(final float[] expected, final float[] actual) {
    if (expected == null || actual == null) {
      throw new IllegalArgumentException("Vector arrays must not be null.");
    }
    validateSameLength(expected.length, actual.length, "Vector sizes must match.");
    double errorSquared = 0.0;
    double signalSquared = 0.0;
    for (int axis = 0; axis < expected.length; axis++) {
      final double difference = expected[axis] - actual[axis];
      errorSquared += difference * difference;
      signalSquared += (double) expected[axis] * expected[axis];
    }
    return signalSquared == 0.0 ? 0.0 : Math.sqrt(errorSquared / signalSquared);
  }

  private static void validateSameLength(
      final int originalLength, final int reconstructedLength, final String message) {
    if (originalLength != reconstructedLength) {
      throw new IllegalArgumentException(message);
    }
  }
}

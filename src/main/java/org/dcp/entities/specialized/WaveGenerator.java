/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Generates common periodic waveforms as double samples. */
public final class WaveGenerator {

  private WaveGenerator() {}

  public static double[] generateSine(
      final int samples, final double frequency, final double sampleRate, final double amplitude) {
    validate(samples, frequency, sampleRate);
    final double[] result = new double[samples];
    for (int index = 0; index < samples; index++) {
      result[index] = amplitude * Math.sin(2.0 * Math.PI * frequency * index / sampleRate);
    }
    return result;
  }

  public static double[] generateSquare(
      final int samples, final double frequency, final double sampleRate, final double amplitude) {
    validate(samples, frequency, sampleRate);
    final double[] result = new double[samples];
    for (int index = 0; index < samples; index++) {
      final double phase =
          (frequency * index / sampleRate) - Math.floor(frequency * index / sampleRate);
      result[index] = (phase < 0.5 ? amplitude : -amplitude);
    }
    return result;
  }

  public static double[] generateTriangle(
      final int samples, final double frequency, final double sampleRate, final double amplitude) {
    validate(samples, frequency, sampleRate);
    final double[] result = new double[samples];
    for (int index = 0; index < samples; index++) {
      double phase = (frequency * index / sampleRate) % 1.0;
      if (phase < 0.0) phase += 1.0;
      result[index] = amplitude * (phase < 0.5 ? (4.0 * phase - 1.0) : (3.0 - 4.0 * phase));
    }
    return result;
  }

  private static void validate(final int samples, final double frequency, final double sampleRate) {
    if (samples < 0) {
      throw new IllegalArgumentException(String.format("Samples cannot be negative: %d", samples));
    }
    if (!(sampleRate > 0.0) || Double.isInfinite(sampleRate)) {
      throw new IllegalArgumentException("Sample rate must be positive and finite.");
    }
    if (Double.isNaN(frequency) || Double.isInfinite(frequency)) {
      throw new IllegalArgumentException("Frequency must be finite.");
    }
  }
}

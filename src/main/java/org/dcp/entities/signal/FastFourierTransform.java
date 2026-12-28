/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.signal;

/**
 * Radix-2 Cooley-Tukey Fast Fourier Transform for power-of-two real/imaginary arrays.
 *
 * <p>Twiddle factors are precomputed once per transform to avoid accumulated multiplicative drift.
 * {@link #forward} uses the negative exponent and {@link #inverse} uses the positive exponent and
 * normalizes by the transform length.
 */
public final class FastFourierTransform {

  private FastFourierTransform() {}

  public static void forward(final double[] real, final double[] imaginary) {
    transform(real, imaginary, false);
  }

  public static void inverse(final double[] real, final double[] imaginary) {
    transform(real, imaginary, true);
  }

  private static void transform(
      final double[] real, final double[] imaginary, final boolean inverse) {
    if (real == null || imaginary == null) {
      throw new IllegalArgumentException("Transform arrays must not be null.");
    }
    if (real.length != imaginary.length) {
      throw new IllegalArgumentException("Real and imaginary arrays must have the same length.");
    }
    final int length = real.length;
    if (length == 0) return;
    if ((length & (length - 1)) != 0) {
      throw new IllegalArgumentException(
          String.format("FFT length must be a power of two: %d", length));
    }
    int reversed = 0;
    for (int index = 0; index < length; index++) {
      if (index < reversed) {
        final double tempReal = real[index];
        real[index] = real[reversed];
        real[reversed] = tempReal;
        final double tempImaginary = imaginary[index];
        imaginary[index] = imaginary[reversed];
        imaginary[reversed] = tempImaginary;
      }
      int bit = length >>> 1;
      while (bit > 0 && (reversed & bit) != 0) {
        reversed ^= bit;
        bit >>>= 1;
      }
      reversed ^= bit;
    }
    final int halfLength = length >>> 1;
    final double[] cosine = new double[halfLength];
    final double[] sine = new double[halfLength];
    final double direction = inverse ? 2.0 : -2.0;
    for (int index = 0; index < halfLength; index++) {
      final double angle = direction * Math.PI * index / length;
      cosine[index] = Math.cos(angle);
      sine[index] = Math.sin(angle);
    }
    for (int span = 2; span <= length; span <<= 1) {
      final int half = span >>> 1;
      final int twiddleStep = length / span;
      for (int offset = 0; offset < length; offset += span) {
        for (int butterfly = 0; butterfly < half; butterfly++) {
          final int even = offset + butterfly;
          final int odd = even + half;
          final int tableIndex = butterfly * twiddleStep;
          final double twiddleReal = cosine[tableIndex];
          final double twiddleImaginary = sine[tableIndex];
          final double oddReal = real[odd] * twiddleReal - imaginary[odd] * twiddleImaginary;
          final double oddImaginary = real[odd] * twiddleImaginary + imaginary[odd] * twiddleReal;
          real[odd] = real[even] - oddReal;
          imaginary[odd] = imaginary[even] - oddImaginary;
          real[even] += oddReal;
          imaginary[even] += oddImaginary;
        }
      }
    }
    if (inverse) {
      for (int index = 0; index < length; index++) {
        real[index] /= length;
        imaginary[index] /= length;
      }
    }
  }
}

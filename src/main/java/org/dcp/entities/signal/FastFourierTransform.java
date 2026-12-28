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
 * <p>Arrays are transformed in place. {@link #forward} uses the negative exponent and {@link
 * #inverse} uses the positive exponent and normalizes by the transform length.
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
    for (int span = 2; span <= length; span <<= 1) {
      final double angle = (inverse ? 2.0 : -2.0) * Math.PI / span;
      final double stepReal = Math.cos(angle);
      final double stepImaginary = Math.sin(angle);
      for (int offset = 0; offset < length; offset += span) {
        double twiddleReal = 1.0;
        double twiddleImaginary = 0.0;
        for (int half = 0; half < span / 2; half++) {
          final int even = offset + half;
          final int odd = even + span / 2;
          final double oddReal = real[odd] * twiddleReal - imaginary[odd] * twiddleImaginary;
          final double oddImaginary = real[odd] * twiddleImaginary + imaginary[odd] * twiddleReal;
          real[odd] = real[even] - oddReal;
          imaginary[odd] = imaginary[even] - oddImaginary;
          real[even] += oddReal;
          imaginary[even] += oddImaginary;
          final double nextTwiddleReal = twiddleReal * stepReal - twiddleImaginary * stepImaginary;
          twiddleImaginary = twiddleReal * stepImaginary + twiddleImaginary * stepReal;
          twiddleReal = nextTwiddleReal;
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

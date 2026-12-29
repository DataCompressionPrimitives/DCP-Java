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
 * Modified Discrete Cosine Transform (MDCT) and inverse MDCT for lapped audio blocks.
 *
 * <p>A frame has {@code 2N} samples and produces {@code N} spectral coefficients. Use a sine or
 * other valid TDAC analysis/synthesis window and overlap-add adjacent inverse blocks to reconstruct
 * an audio stream.
 */
public final class ModifiedDiscreteCosineTransform {

  private ModifiedDiscreteCosineTransform() {}

  public static double[] forwardFast(final double[] frame) {
    validateFrame(frame);
    final int coefficients = frame.length / 2;
    if ((coefficients & (coefficients - 1)) != 0) return forward(frame);
    final int transformLength = 4 * coefficients;
    final double[] real = new double[transformLength];
    final double[] imaginary = new double[transformLength];
    System.arraycopy(frame, 0, real, 0, frame.length);
    FastFourierTransform.forward(real, imaginary);
    final double[] spectrum = new double[coefficients];
    for (int k = 0; k < coefficients; k++) {
      final int bin = 2 * k + 1;
      final double phase = Math.PI * (coefficients + 1) * bin / (4.0 * coefficients);
      spectrum[k] = real[bin] * Math.cos(phase) + imaginary[bin] * Math.sin(phase);
    }
    return spectrum;
  }

  public static double[] inverseFast(final double[] spectrum) {
    validateSpectrum(spectrum);
    final int coefficients = spectrum.length;
    if ((coefficients & (coefficients - 1)) != 0) return inverse(spectrum);
    final int transformLength = 4 * coefficients;
    final double[] real = new double[transformLength];
    final double[] imaginary = new double[transformLength];
    for (int k = 0; k < coefficients; k++) {
      final int bin = 2 * k + 1;
      final double phase = Math.PI * (coefficients + 1) * bin / (4.0 * coefficients);
      final double scaled = 4.0 * spectrum[k];
      final double cosine = Math.cos(phase);
      final double sine = Math.sin(phase);
      real[bin] = scaled * cosine;
      imaginary[bin] = scaled * sine;
      real[transformLength - bin] = scaled * cosine;
      imaginary[transformLength - bin] = -scaled * sine;
    }
    FastFourierTransform.inverse(real, imaginary);
    final double[] frame = new double[2 * coefficients];
    System.arraycopy(real, 0, frame, 0, frame.length);
    return frame;
  }

  public static double[] forward(final double[] frame) {
    validateFrame(frame);
    final int coefficients = frame.length / 2;
    final double[] spectrum = new double[coefficients];
    final double scale = Math.PI / coefficients;
    for (int k = 0; k < coefficients; k++) {
      double sum = 0.0;
      for (int n = 0; n < frame.length; n++) {
        sum += frame[n] * Math.cos(scale * (n + 0.5 + coefficients / 2.0) * (k + 0.5));
      }
      spectrum[k] = sum;
    }
    return spectrum;
  }

  public static double[] inverse(final double[] spectrum) {
    validateSpectrum(spectrum);
    final int coefficients = spectrum.length;
    final double[] frame = new double[2 * coefficients];
    final double scale = Math.PI / coefficients;
    final double normalization = 2.0 / coefficients;
    for (int n = 0; n < frame.length; n++) {
      double sum = 0.0;
      for (int k = 0; k < coefficients; k++) {
        sum += spectrum[k] * Math.cos(scale * (n + 0.5 + coefficients / 2.0) * (k + 0.5));
      }
      frame[n] = normalization * sum;
    }
    return frame;
  }

  private static void validateFrame(final double[] frame) {
    if (frame == null || (frame.length & 1) != 0 || frame.length == 0) {
      throw new IllegalArgumentException("MDCT frame length must be a positive even number.");
    }
  }

  private static void validateSpectrum(final double[] spectrum) {
    if (spectrum == null || spectrum.length == 0) {
      throw new IllegalArgumentException("MDCT spectrum must not be empty.");
    }
  }

  public static double[] sineWindow(final int frameLength) {
    if (frameLength <= 0) {
      throw new IllegalArgumentException("Window length must be positive.");
    }
    final double[] window = new double[frameLength];
    for (int index = 0; index < frameLength; index++) {
      window[index] = Math.sin((Math.PI / frameLength) * (index + 0.5));
    }
    return window;
  }
}

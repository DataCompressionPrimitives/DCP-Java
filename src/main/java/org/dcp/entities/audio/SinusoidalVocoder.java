/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.audio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.dcp.entities.Constants;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Sinusoidal vocoder frame analysis, synthesis and compact parameter framing.
 *
 * <p>Each frame is modeled as a sum of sinusoids (amplitude, frequency in Hz, phase in radians).
 * Analysis picks the strongest spectral peaks from a real DFT; synthesis regenerates the waveform
 * from the coded parameters. Frame parameters are quantized into a small bitstream (16-bit
 * amplitude in sample units, 32-bit deci-Hertz frequency and 16-bit phase) for side-channel or
 * low-rate speech experiments.
 */
public final class SinusoidalVocoder {

  public static final int MAXIMUM_SINUSOIDS = 64;
  private static final int MAXIMUM_SAMPLE_RATE = 1_000_000;
  private static final int AMPLITUDE_BITS = Constants.BITS_IN_A_SHORT;
  private static final int FREQUENCY_BITS = Constants.BITS_IN_AN_INT;
  private static final int PHASE_BITS = Constants.BITS_IN_A_SHORT;
  private static final int COUNT_BITS = Constants.BITS_IN_A_BYTE;
  private static final double AMPLITUDE_QUANTIZATION_MAX = (1 << AMPLITUDE_BITS) - 1.0;
  private static final double PHASE_QUANTIZATION_MAX = (1 << PHASE_BITS) - 1.0;
  private static final double DECIHERTZ_PER_HERTZ = 10.0;
  private static final double FULL_TURN = 2.0 * Math.PI;

  public static final class Sinusoid {
    private final double amplitude;
    private final double frequencyHz;
    private final double phaseRadians;

    public Sinusoid(final double amplitude, final double frequencyHz, final double phaseRadians) {
      if (!(amplitude >= 0.0) || Double.isInfinite(amplitude)) {
        throw new IllegalArgumentException("Amplitude must be finite and non-negative.");
      }
      if (!(frequencyHz >= 0.0) || Double.isInfinite(frequencyHz)) {
        throw new IllegalArgumentException("Frequency must be finite and non-negative.");
      }
      if (!Double.isFinite(phaseRadians)) {
        throw new IllegalArgumentException("Phase must be finite.");
      }
      this.amplitude = amplitude;
      this.frequencyHz = frequencyHz;
      this.phaseRadians = phaseRadians;
    }

    public double amplitude() {
      return amplitude;
    }

    public double frequencyHz() {
      return frequencyHz;
    }

    public double phaseRadians() {
      return phaseRadians;
    }
  }

  public static final class Frame {
    private final int sampleRate;
    private final int sampleCount;
    private final Sinusoid[] sinusoids;

    public Frame(final int sampleRate, final int sampleCount, final Sinusoid[] sinusoids) {
      if (sampleRate <= 0 || sampleRate > MAXIMUM_SAMPLE_RATE) {
        throw new IllegalArgumentException(
            "Sample rate must be in range 1-" + MAXIMUM_SAMPLE_RATE + " Hz.");
      }
      if (sampleCount <= 0) {
        throw new IllegalArgumentException("Sample count must be positive.");
      }
      if (sinusoids == null || sinusoids.length > MAXIMUM_SINUSOIDS) {
        throw new IllegalArgumentException(
            "Sinusoid list must not be null or exceed " + MAXIMUM_SINUSOIDS + " entries.");
      }
      for (final Sinusoid sinusoid : sinusoids) {
        if (sinusoid == null) {
          throw new IllegalArgumentException("Sinusoid entries must not be null.");
        }
      }
      this.sampleRate = sampleRate;
      this.sampleCount = sampleCount;
      this.sinusoids = sinusoids.clone();
    }

    public int sampleRate() {
      return sampleRate;
    }

    public int sampleCount() {
      return sampleCount;
    }

    public Sinusoid[] sinusoids() {
      return sinusoids.clone();
    }
  }

  private SinusoidalVocoder() {}

  public static Frame analyze(
      final short[] samples, final int sampleRate, final int sinusoidCount) {
    if (samples == null || samples.length == 0) {
      throw new IllegalArgumentException("Samples must not be null or empty.");
    }
    if (sampleRate <= 0 || sampleRate > MAXIMUM_SAMPLE_RATE) {
      throw new IllegalArgumentException(
          "Sample rate must be in range 1-" + MAXIMUM_SAMPLE_RATE + " Hz.");
    }
    final int maximumBins = samples.length / 2 + 1;
    if (sinusoidCount < 1 || sinusoidCount > MAXIMUM_SINUSOIDS || sinusoidCount > maximumBins) {
      throw new IllegalArgumentException("Invalid sinusoid count for the frame.");
    }
    final int length = samples.length;
    final double[] real = new double[maximumBins];
    final double[] imaginary = new double[maximumBins];
    for (int bin = 0; bin < maximumBins; bin++) {
      double sumReal = 0.0;
      double sumImaginary = 0.0;
      for (int sample = 0; sample < length; sample++) {
        final double angle = -2.0 * Math.PI * bin * sample / length;
        final double value = samples[sample];
        sumReal += value * Math.cos(angle);
        sumImaginary += value * Math.sin(angle);
      }
      real[bin] = sumReal;
      imaginary[bin] = sumImaginary;
    }
    final double[] magnitude = new double[maximumBins];
    for (int bin = 0; bin < maximumBins; bin++) {
      magnitude[bin] = Math.hypot(real[bin], imaginary[bin]);
    }
    final List<Integer> peaks = new ArrayList<>();
    for (int bin = 0; bin < maximumBins; bin++) {
      final double left = bin > 0 ? magnitude[bin - 1] : -1.0;
      final double right = bin + 1 < maximumBins ? magnitude[bin + 1] : -1.0;
      if (magnitude[bin] > 0.0 && magnitude[bin] >= left && magnitude[bin] >= right) {
        peaks.add(bin);
      }
    }
    peaks.sort(
        Comparator.comparingDouble((Integer bin) -> magnitude[bin])
            .reversed()
            .thenComparingInt(bin -> bin));
    final List<Integer> selected = new ArrayList<>();
    for (final int bin : peaks) {
      if (selected.size() >= sinusoidCount) break;
      boolean nearExisting = false;
      for (final int existing : selected) {
        if (Math.abs(existing - bin) <= 1) {
          nearExisting = true;
          break;
        }
      }
      if (!nearExisting) selected.add(bin);
    }
    if (selected.size() < sinusoidCount) {
      for (final int bin : peaks) {
        if (selected.size() >= sinusoidCount) break;
        if (!selected.contains(bin)) selected.add(bin);
      }
    }
    final Sinusoid[] sinusoids = new Sinusoid[selected.size()];
    for (int index = 0; index < sinusoids.length; index++) {
      final int bin = selected.get(index);
      final double scale = bin == 0 || bin == maximumBins - 1 ? 1.0 / length : 2.0 / length;
      final double amplitude = magnitude[bin] * scale;
      final double frequency = (double) bin * sampleRate / length;
      final double phase = Math.atan2(imaginary[bin], real[bin]);
      sinusoids[index] = new Sinusoid(amplitude, frequency, phase);
    }
    return new Frame(sampleRate, length, sinusoids);
  }

  public static short[] synthesize(final Frame frame) {
    if (frame == null) throw new IllegalArgumentException("Frame must not be null.");
    final short[] samples = new short[frame.sampleCount()];
    final Sinusoid[] sinusoids = frame.sinusoids();
    for (int sample = 0; sample < samples.length; sample++) {
      double value = 0.0;
      for (final Sinusoid sinusoid : sinusoids) {
        final double angle =
            2.0 * Math.PI * sinusoid.frequencyHz() * sample / frame.sampleRate()
                + sinusoid.phaseRadians();
        value += sinusoid.amplitude() * Math.cos(angle);
      }
      final long rounded = Math.round(value);
      samples[sample] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, rounded));
    }
    return samples;
  }

  public static void encodeTo(final BitOutputStream output, final Frame frame) {
    if (output == null) throw new IllegalArgumentException("Output must not be null.");
    if (frame == null) throw new IllegalArgumentException("Frame must not be null.");
    new UnsignedInteger(frame.sampleRate(), Constants.BITS_IN_AN_INT).writeTo(output);
    new UnsignedInteger(frame.sampleCount(), Constants.BITS_IN_AN_INT).writeTo(output);
    final Sinusoid[] sinusoids = frame.sinusoids();
    new UnsignedInteger(sinusoids.length, COUNT_BITS).writeTo(output);
    for (final Sinusoid sinusoid : sinusoids) {
      final long amplitude = Math.round(Math.min(AMPLITUDE_QUANTIZATION_MAX, sinusoid.amplitude()));
      final long frequency = Math.round(sinusoid.frequencyHz() * DECIHERTZ_PER_HERTZ);
      final double wrappedPhase =
          sinusoid.phaseRadians()
              - 2.0 * Math.PI * Math.floor((sinusoid.phaseRadians() + Math.PI) / (2.0 * Math.PI));
      final long phase =
          Math.round((wrappedPhase + Math.PI) / FULL_TURN * PHASE_QUANTIZATION_MAX)
              & (long) PHASE_QUANTIZATION_MAX;
      new UnsignedInteger(amplitude, AMPLITUDE_BITS).writeTo(output);
      new UnsignedInteger(frequency, FREQUENCY_BITS).writeTo(output);
      new UnsignedInteger(phase, PHASE_BITS).writeTo(output);
    }
  }

  public static Frame decodeFrom(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int sampleRate =
        (int) new UnsignedInteger(Constants.BITS_IN_AN_INT).readFrom(input).value();
    final int sampleCount =
        (int) new UnsignedInteger(Constants.BITS_IN_AN_INT).readFrom(input).value();
    final int count = (int) new UnsignedInteger(COUNT_BITS).readFrom(input).value();
    if (count > MAXIMUM_SINUSOIDS) {
      throw new IllegalArgumentException("Encoded sinusoid count exceeds the maximum.");
    }
    final Sinusoid[] sinusoids = new Sinusoid[count];
    for (int index = 0; index < count; index++) {
      final double amplitude = new UnsignedInteger(AMPLITUDE_BITS).readFrom(input).value();
      final double frequency =
          new UnsignedInteger(FREQUENCY_BITS).readFrom(input).value() / DECIHERTZ_PER_HERTZ;
      final int phaseValue = (int) new UnsignedInteger(PHASE_BITS).readFrom(input).value();
      final double phase = phaseValue * FULL_TURN / PHASE_QUANTIZATION_MAX - Math.PI;
      sinusoids[index] = new Sinusoid(amplitude, frequency, phase);
    }
    return new Frame(sampleRate, sampleCount, sinusoids);
  }
}

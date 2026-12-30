/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.audio;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.audio.SinusoidalVocoder;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class SinusoidalVocoderTest {

  @Test
  public void testSinusoidalVocoderAnalysisSynthesisAndFraming() {
    final int sampleRate = 8000;
    final int frameLength = 256;
    final double[] frequencies = {
      14.0 * sampleRate / frameLength,
      35.0 * sampleRate / frameLength,
      54.0 * sampleRate / frameLength
    };
    final double[] amplitudes = {12000.0, 6000.0, 3000.0};
    final double[] phases = {0.3, -0.7, 1.1};
    final short[] samples = new short[frameLength];
    for (int sample = 0; sample < frameLength; sample++) {
      double value = 0.0;
      for (int tone = 0; tone < frequencies.length; tone++) {
        value +=
            amplitudes[tone]
                * Math.sin(2.0 * Math.PI * frequencies[tone] * sample / sampleRate + phases[tone]);
      }
      samples[sample] = (short) Math.round(value);
    }
    final SinusoidalVocoder.Frame frame =
        SinusoidalVocoder.analyze(samples, sampleRate, frequencies.length);
    assertEquals(frameLength, frame.sampleCount());
    assertEquals(sampleRate, frame.sampleRate());
    assertEquals(frequencies.length, frame.sinusoids().length);
    final boolean[] matched = new boolean[frequencies.length];
    for (final SinusoidalVocoder.Sinusoid sinusoid : frame.sinusoids()) {
      for (int tone = 0; tone < frequencies.length; tone++) {
        if (!matched[tone] && Math.abs(sinusoid.frequencyHz() - frequencies[tone]) < 1.0) {
          matched[tone] = true;
          assertEquals(amplitudes[tone], sinusoid.amplitude(), 50.0);
          break;
        }
      }
    }
    for (final boolean found : matched) assertTrue("Missing detected sinusoid", found);
    final short[] synthesized = SinusoidalVocoder.synthesize(frame);
    assertTrue(
        "Sinusoidal synthesis SNR too low: " + snr(samples, synthesized),
        snr(samples, synthesized) > 25.0);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SinusoidalVocoder.encodeTo(output, frame);
      final byte[] encoded = output.toByteArray();
      final SinusoidalVocoder.Frame decoded =
          SinusoidalVocoder.decodeFrom(new ByteArrayBitInputStream(encoded));
      assertEquals(frame.sampleRate(), decoded.sampleRate());
      assertEquals(frame.sampleCount(), decoded.sampleCount());
      assertEquals(frame.sinusoids().length, decoded.sinusoids().length);
      final short[] decodedSamples = SinusoidalVocoder.synthesize(decoded);
      assertTrue(
          "Coded sinusoidal SNR too low: " + snr(samples, decodedSamples),
          snr(samples, decodedSamples) > 20.0);
      for (int tone = 0; tone < frame.sinusoids().length; tone++) {
        assertEquals(
            frame.sinusoids()[tone].frequencyHz(), decoded.sinusoids()[tone].frequencyHz(), 0.11);
      }
    }
    expectIllegal(() -> SinusoidalVocoder.analyze(null, 8000, 3));
    expectIllegal(() -> SinusoidalVocoder.analyze(new short[0], 8000, 3));
    expectIllegal(() -> SinusoidalVocoder.analyze(new short[32], 0, 3));
    expectIllegal(() -> SinusoidalVocoder.analyze(new short[32], 8000, 0));
    expectIllegal(() -> SinusoidalVocoder.analyze(new short[32], 8000, 65));
    expectIllegal(() -> SinusoidalVocoder.analyze(new short[4], 8000, 4));
    expectIllegal(() -> SinusoidalVocoder.synthesize(null));
    expectIllegal(() -> SinusoidalVocoder.encodeTo(null, frame));
    expectIllegal(() -> SinusoidalVocoder.encodeTo(new ByteArrayBitOutputStream(), null));
    expectIllegal(() -> SinusoidalVocoder.decodeFrom(null));
  }

  private static double snr(final short[] expected, final short[] actual) {
    double signal = 0.0;
    double noise = 0.0;
    for (int index = 0; index < expected.length; index++) {
      signal += (double) expected[index] * expected[index];
      final double difference = expected[index] - actual[index];
      noise += difference * difference;
    }
    if (noise == 0.0) return 99.0;
    return 10.0 * Math.log10(signal / noise);
  }
}

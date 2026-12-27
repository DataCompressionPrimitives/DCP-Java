/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.audio;

import java.util.Arrays;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Simplified MP3-style audio encoder: 576-sample granules, DCT analysis, quantization and adaptive
 * range coding of spectral coefficients.
 */
public final class Mp3AudioExample {

  private static final int FRAME_SIZE = 576;
  private static final byte[] MAGIC = {'D', 'C', 'P', 'M', 'P', '3', 1};

  private Mp3AudioExample() {}

  public static short[] sampleAudio(final int sampleRate, final int sampleCount) {
    final short[] samples = new short[sampleCount];
    for (int index = 0; index < sampleCount; index++) {
      final double t = (double) index / sampleRate;
      final double envelope = 0.25 + 0.75 * Math.exp(-3.0 * t);
      final double value =
          envelope
              * (0.55 * Math.sin(2.0 * Math.PI * 220.0 * t)
                  + 0.25 * Math.sin(2.0 * Math.PI * 440.0 * t)
                  + 0.12 * Math.sin(2.0 * Math.PI * 880.0 * t));
      samples[index] = (short) Math.round(value * 22000.0);
    }
    return samples;
  }

  public static byte[] encode(final short[] samples) {
    final int frameCount = (samples.length + FRAME_SIZE - 1) / FRAME_SIZE;
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBytes(MAGIC);
    new UnsignedInteger(samples.length, 32).writeTo(output);
    final double[][] cosine = cosineTable();
    for (int frame = 0; frame < frameCount; frame++) {
      final double[] spectrum = new double[FRAME_SIZE];
      for (int n = 0; n < FRAME_SIZE; n++) {
        final int sampleIndex = frame * FRAME_SIZE + n;
        final double sample = sampleIndex < samples.length ? samples[sampleIndex] : 0.0;
        for (int k = 0; k < FRAME_SIZE; k++) {
          spectrum[k] += sample * cosine[n][k];
        }
      }
      final double[] normalized = new double[FRAME_SIZE];
      double peak = 0.0;
      for (int k = 0; k < FRAME_SIZE; k++) {
        final double scale = k == 0 ? Math.sqrt(1.0 / FRAME_SIZE) : Math.sqrt(2.0 / FRAME_SIZE);
        normalized[k] = spectrum[k] * scale;
        peak = Math.max(peak, Math.abs(normalized[k]));
      }
      final double step = peak > 0.0 ? peak / 127.0 : 1.0;
      final byte[] quantized = new byte[FRAME_SIZE];
      for (int k = 0; k < FRAME_SIZE; k++) {
        final int value = (int) Math.round(normalized[k] / step);
        quantized[k] = (byte) Math.max(-128, Math.min(127, value));
      }
      final byte[] compressed = encodeFrame(quantized);
      new UnsignedInteger(Float.floatToIntBits((float) step), 32).writeTo(output);
      new UnsignedInteger(compressed.length, 32).writeTo(output);
      output.writeBytes(compressed);
    }
    output.flushBits();
    return output.toByteArray();
  }

  public static short[] decode(final byte[] encoded) {
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final byte[] magic = new byte[MAGIC.length];
    input.readBytes(magic, 0, magic.length);
    if (!Arrays.equals(MAGIC, magic)) {
      throw new IllegalArgumentException("Invalid MP3 example frame stream.");
    }
    final int sampleCount = (int) new UnsignedInteger(32).readFrom(input).value();
    final double[][] cosine = cosineTable();
    final short[] output = new short[sampleCount];
    int outputPosition = 0;
    while (outputPosition < sampleCount) {
      final double step =
          Float.intBitsToFloat((int) new UnsignedInteger(32).readFrom(input).value());
      final int payloadLength = (int) new UnsignedInteger(32).readFrom(input).value();
      final byte[] compressed = new byte[payloadLength];
      input.readBytes(compressed, 0, payloadLength);
      final byte[] quantized = decodeFrame(compressed);
      final double[] spectrum = new double[FRAME_SIZE];
      for (int k = 0; k < FRAME_SIZE; k++) {
        spectrum[k] = quantized[k] * step;
      }
      for (int n = 0; n < FRAME_SIZE && outputPosition < sampleCount; n++) {
        double sample = spectrum[0] * Math.sqrt(1.0 / FRAME_SIZE);
        for (int k = 1; k < FRAME_SIZE; k++) {
          sample += spectrum[k] * Math.sqrt(2.0 / FRAME_SIZE) * cosine[n][k];
        }
        output[outputPosition++] =
            (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(sample)));
      }
    }
    return output;
  }

  public static double snr(final short[] original, final short[] reconstructed) {
    double signal = 0.0;
    double noise = 0.0;
    for (int index = 0; index < original.length; index++) {
      signal += (double) original[index] * original[index];
      final double difference = original[index] - reconstructed[index];
      noise += difference * difference;
    }
    return noise == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10(signal / noise);
  }

  private static byte[] encodeFrame(final byte[] quantized) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().encodeTo(output, new ByteArrayBitInputStream(quantized), quantized.length);
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] decodeFrame(final byte[] compressed) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().decodeFrom(new ByteArrayBitInputStream(compressed), output, FRAME_SIZE);
    output.flushBits();
    return output.toByteArray();
  }

  private static double[][] cosineTable() {
    final double[][] cosine = new double[FRAME_SIZE][FRAME_SIZE];
    for (int n = 0; n < FRAME_SIZE; n++) {
      for (int k = 0; k < FRAME_SIZE; k++) {
        cosine[n][k] = Math.cos((Math.PI * (n + 0.5) * k) / FRAME_SIZE);
      }
    }
    return cosine;
  }

  public static void main(final String[] args) {
    final short[] original = sampleAudio(8000, FRAME_SIZE * 4);
    final byte[] encoded = encode(original);
    final short[] decoded = decode(encoded);
    System.out.printf(
        "MP3-style audio: %d samples -> %d bytes (raw PCM %d bytes), SNR=%.2f dB%n",
        original.length, encoded.length, original.length * 2, snr(original, decoded));
  }
}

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
import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.signal.DiscreteCosineTransform;
import org.dcp.entities.specialized.WaveGenerator;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Simplified MP3-style audio encoder: 576-sample granules, orthonormal DCT analysis, adaptive
 * scalar quantization and range coding of spectral coefficients.
 */
public final class Mp3AudioExample {

  private static final int FRAME_SIZE = 576;
  private static final byte[] MAGIC = {'D', 'C', 'P', 'M', 'P', '3', 1};

  private Mp3AudioExample() {}

  public static short[] sampleAudio(final int sampleRate, final int sampleCount) {
    final double[] fundamental = WaveGenerator.generateSine(sampleCount, 220.0, sampleRate, 0.55);
    final double[] secondHarmonic =
        WaveGenerator.generateSine(sampleCount, 440.0, sampleRate, 0.25);
    final double[] thirdHarmonic = WaveGenerator.generateSine(sampleCount, 880.0, sampleRate, 0.12);
    final short[] samples = new short[sampleCount];
    for (int index = 0; index < sampleCount; index++) {
      final double envelope = 0.25 + 0.75 * Math.exp(-3.0 * index / sampleRate);
      final double value =
          envelope * (fundamental[index] + secondHarmonic[index] + thirdHarmonic[index]);
      samples[index] = (short) Math.round(value * 22000.0);
    }
    return samples;
  }

  public static byte[] encode(final short[] samples) {
    final int frameCount = (samples.length + FRAME_SIZE - 1) / FRAME_SIZE;
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBytes(MAGIC);
    new UnsignedInteger(samples.length, 32).writeTo(output);
    for (int frame = 0; frame < frameCount; frame++) {
      final double[] samplesInFrame = new double[FRAME_SIZE];
      for (int n = 0; n < FRAME_SIZE; n++) {
        final int sampleIndex = frame * FRAME_SIZE + n;
        samplesInFrame[n] = sampleIndex < samples.length ? samples[sampleIndex] : 0.0;
      }
      final double[] normalized = DiscreteCosineTransform.forward(samplesInFrame);
      double peak = 0.0;
      for (final double value : normalized) peak = Math.max(peak, Math.abs(value));
      final double step = peak > 0.0 ? peak / 127.0 : 1.0;
      final int[] quantizedValues = ScalarQuantizer.quantize(normalized, step);
      final byte[] quantized = new byte[FRAME_SIZE];
      for (int k = 0; k < FRAME_SIZE; k++) {
        final int value = quantizedValues[k];
        if (value < -128 || value > 127) {
          throw new IllegalStateException("Adaptive MP3 example quantization overflow.");
        }
        quantized[k] = (byte) value;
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
    final short[] output = new short[sampleCount];
    int outputPosition = 0;
    while (outputPosition < sampleCount) {
      final double step =
          Float.intBitsToFloat((int) new UnsignedInteger(32).readFrom(input).value());
      final int payloadLength = (int) new UnsignedInteger(32).readFrom(input).value();
      final byte[] compressed = new byte[payloadLength];
      input.readBytes(compressed, 0, payloadLength);
      final byte[] quantized = decodeFrame(compressed);
      final double[] spectrum = ScalarQuantizer.dequantize(quantized, step);
      final double[] samples = DiscreteCosineTransform.inverse(spectrum);
      for (int n = 0; n < FRAME_SIZE && outputPosition < sampleCount; n++) {
        output[outputPosition++] =
            (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(samples[n])));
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

  public static void main(final String[] args) {
    final short[] original = sampleAudio(8000, FRAME_SIZE * 4);
    final byte[] encoded = encode(original);
    final short[] decoded = decode(encoded);
    System.out.printf(
        "MP3-style audio: %d samples -> %d bytes (raw PCM %d bytes), SNR=%.2f dB%n",
        original.length, encoded.length, original.length * 2, snr(original, decoded));
  }
}

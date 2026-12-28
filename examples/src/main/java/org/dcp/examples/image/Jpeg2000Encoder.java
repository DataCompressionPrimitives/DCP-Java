/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

import java.io.ByteArrayOutputStream;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.signal.DiscreteWaveletTransform;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.dcp.util.ZigZagUtil;

/**
 * Simplified JPEG 2000-style grayscale image codec using DCP's CDF 9/7 lifting wavelet,
 * ScalarQuantizer and RangeCodec. This is a readable example pipeline, not a full ISO 15444
 * codestream implementation.
 */
public final class Jpeg2000Encoder {

  private static final byte[] MAGIC = {'D', 'C', 'P', 'J', '2', 'K', 1};

  private Jpeg2000Encoder() {}

  public static byte[] encode(
      final int width,
      final int height,
      final int[] pixels,
      final int levels,
      final double quantizationStep) {
    if (width <= 0 || height <= 0 || pixels == null || pixels.length != width * height) {
      throw new IllegalArgumentException("Invalid grayscale image dimensions.");
    }
    if (levels < 1 || levels > 4) {
      throw new IllegalArgumentException("Wavelet levels must be in range 1-4.");
    }
    final int paddedWidth = pad(width, levels);
    final int paddedHeight = pad(height, levels);
    final double[] coefficients = new double[paddedWidth * paddedHeight];
    for (int y = 0; y < paddedHeight; y++) {
      for (int x = 0; x < paddedWidth; x++) {
        coefficients[y * paddedWidth + x] =
            pixels[Math.min(height - 1, y) * width + Math.min(width - 1, x)] & 0xFF;
      }
    }
    forwardLevels(coefficients, paddedWidth, paddedHeight, levels);
    final int[] quantized = ScalarQuantizer.quantize(coefficients, quantizationStep);
    final byte[] varints = toVarints(quantized);
    final byte[] compressed = compress(varints);

    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBytes(MAGIC);
    new UnsignedInteger(width, 16).writeTo(output);
    new UnsignedInteger(height, 16).writeTo(output);
    new UnsignedInteger(levels, 8).writeTo(output);
    new Decimal(quantizationStep).writeTo(output);
    new UnsignedInteger(varints.length, 32).writeTo(output);
    new UnsignedInteger(compressed.length, 32).writeTo(output);
    output.writeBytes(compressed);
    output.flushBits();
    return output.toByteArray();
  }

  public static int[] decode(final byte[] encoded) {
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final byte[] magic = new byte[MAGIC.length];
    input.readBytes(magic, 0, magic.length);
    if (!java.util.Arrays.equals(MAGIC, magic)) {
      throw new IllegalArgumentException("Invalid JPEG 2000 example stream.");
    }
    final int width = (int) new UnsignedInteger(16).readFrom(input).value();
    final int height = (int) new UnsignedInteger(16).readFrom(input).value();
    final int levels = (int) new UnsignedInteger(8).readFrom(input).value();
    final double step = new Decimal().readFrom(input).doubleValue();
    final int varintLength = (int) new UnsignedInteger(32).readFrom(input).value();
    final int compressedLength = (int) new UnsignedInteger(32).readFrom(input).value();
    if (width < 1 || height < 1 || levels < 1 || levels > 4) {
      throw new IllegalArgumentException("Invalid JPEG 2000 example header.");
    }
    final byte[] compressed = new byte[compressedLength];
    input.readBytes(compressed, 0, compressedLength);
    final byte[] varints = decompress(compressed, varintLength);
    final int paddedWidth = pad(width, levels);
    final int paddedHeight = pad(height, levels);
    final int[] quantized = fromVarints(varints, paddedWidth * paddedHeight);
    final double[] coefficients = ScalarQuantizer.dequantize(quantized, step);
    inverseLevels(coefficients, paddedWidth, paddedHeight, levels);
    final int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        pixels[y * width + x] =
            Math.max(0, Math.min(255, (int) Math.round(coefficients[y * paddedWidth + x])));
      }
    }
    return pixels;
  }

  private static int pad(final int size, final int levels) {
    final int multiple = 1 << levels;
    return ((size + multiple - 1) / multiple) * multiple;
  }

  private static void forwardLevels(
      final double[] data, final int width, final int height, final int levels) {
    if (levels == 0) return;
    forward2D(data, width, height);
    final int halfWidth = width / 2;
    final int halfHeight = height / 2;
    final double[] approximation = new double[halfWidth * halfHeight];
    for (int y = 0; y < halfHeight; y++) {
      System.arraycopy(data, y * width, approximation, y * halfWidth, halfWidth);
    }
    forwardLevels(approximation, halfWidth, halfHeight, levels - 1);
    for (int y = 0; y < halfHeight; y++) {
      System.arraycopy(approximation, y * halfWidth, data, y * width, halfWidth);
    }
  }

  private static void inverseLevels(
      final double[] data, final int width, final int height, final int levels) {
    if (levels == 0) return;
    final int halfWidth = width / 2;
    final int halfHeight = height / 2;
    final double[] approximation = new double[halfWidth * halfHeight];
    for (int y = 0; y < halfHeight; y++) {
      System.arraycopy(data, y * width, approximation, y * halfWidth, halfWidth);
    }
    inverseLevels(approximation, halfWidth, halfHeight, levels - 1);
    for (int y = 0; y < halfHeight; y++) {
      System.arraycopy(approximation, y * halfWidth, data, y * width, halfWidth);
    }
    inverse2D(data, width, height);
  }

  private static void forward2D(final double[] data, final int width, final int height) {
    for (int y = 0; y < height; y++) {
      final double[] row = new double[width];
      System.arraycopy(data, y * width, row, 0, width);
      final double[] transformed = DiscreteWaveletTransform.lift97Forward(row);
      System.arraycopy(transformed, 0, data, y * width, width);
    }
    for (int x = 0; x < width; x++) {
      final double[] column = new double[height];
      for (int y = 0; y < height; y++) column[y] = data[y * width + x];
      final double[] transformed = DiscreteWaveletTransform.lift97Forward(column);
      for (int y = 0; y < height; y++) data[y * width + x] = transformed[y];
    }
  }

  private static void inverse2D(final double[] data, final int width, final int height) {
    for (int x = 0; x < width; x++) {
      final double[] column = new double[height];
      for (int y = 0; y < height; y++) column[y] = data[y * width + x];
      final double[] inverse = DiscreteWaveletTransform.lift97Inverse(column);
      for (int y = 0; y < height; y++) data[y * width + x] = inverse[y];
    }
    for (int y = 0; y < height; y++) {
      final double[] row = new double[width];
      System.arraycopy(data, y * width, row, 0, width);
      final double[] inverse = DiscreteWaveletTransform.lift97Inverse(row);
      System.arraycopy(inverse, 0, data, y * width, width);
    }
  }

  private static byte[] toVarints(final int[] values) {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    for (final int value : values) {
      int zigzag = ZigZagUtil.zigzagEncode(value);
      while ((zigzag & ~0x7F) != 0) {
        output.write((zigzag & 0x7F) | 0x80);
        zigzag >>>= 7;
      }
      output.write(zigzag & 0x7F);
    }
    return output.toByteArray();
  }

  private static int[] fromVarints(final byte[] data, final int count) {
    final int[] values = new int[count];
    int position = 0;
    for (int index = 0; index < count; index++) {
      int zigzag = 0;
      int shift = 0;
      while (true) {
        if (position >= data.length) {
          throw new IllegalArgumentException("Truncated latent varint stream.");
        }
        final int current = data[position++] & 0xFF;
        zigzag |= (current & 0x7F) << shift;
        if ((current & 0x80) == 0) break;
        shift += 7;
        if (shift > 35) throw new IllegalArgumentException("Varint too long.");
      }
      values[index] = ZigZagUtil.zigzagDecode(zigzag);
    }
    return values;
  }

  private static byte[] compress(final byte[] data) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().encodeTo(output, new ByteArrayBitInputStream(data), data.length);
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] decompress(final byte[] compressed, final int length) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().decodeFrom(new ByteArrayBitInputStream(compressed), output, length);
    output.flushBits();
    return output.toByteArray();
  }
}

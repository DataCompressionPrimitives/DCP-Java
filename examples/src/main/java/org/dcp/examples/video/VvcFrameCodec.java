/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import java.io.ByteArrayOutputStream;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.signal.DiscreteCosineTransform;
import org.dcp.entities.specialized.IntraPredictor;
import org.dcp.entities.specialized.LoopFilter;
import org.dcp.entities.specialized.Quadtree;
import org.dcp.examples.ExampleStreams;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Simplified VVC-style intra frame codec using quadtree partitioning, intra prediction, DCT
 * transform, scalar quantization, range coding and a simple deblocking loop filter. This is a
 * DCP-primitives demonstration pipeline, not a standards-compliant H.266/VVC bitstream codec.
 */
public final class VvcFrameCodec {

  private static final byte[] MAGIC = {'D', 'C', 'P', 'V', 'V', 'C', 1};
  private static final int MINIMUM_BLOCK = 4;
  private static final int MAXIMUM_BLOCK = 16;
  private static final int LOOP_FILTER_THRESHOLD = 8;

  private VvcFrameCodec() {}

  public static byte[] encode(
      final int width, final int height, final int[] pixels, final double quantizationStep) {
    validate(width, height, pixels);
    if (!(quantizationStep > 0.0) || Double.isInfinite(quantizationStep)) {
      throw new IllegalArgumentException("Quantization step must be positive and finite.");
    }
    final int paddedWidth = pad(width);
    final int paddedHeight = pad(height);
    final int[] original = padFrame(width, height, pixels, paddedWidth, paddedHeight);
    final int[] reconstructed = new int[paddedWidth * paddedHeight];
    java.util.Arrays.fill(reconstructed, 128);
    final java.util.List<Quadtree.Block> blocks =
        Quadtree.partition(
            paddedWidth,
            paddedHeight,
            MINIMUM_BLOCK,
            MAXIMUM_BLOCK,
            block -> blockVariance(original, paddedWidth, block) > 120.0);
    final ByteArrayOutputStream varints = new ByteArrayOutputStream();
    ExampleStreams.writeVarint(varints, blocks.size());
    for (final Quadtree.Block block : blocks) {
      int bestMode = IntraPredictor.DC;
      long bestSad = Long.MAX_VALUE;
      for (int mode = 0; mode < IntraPredictor.MODE_COUNT; mode++) {
        final int[] prediction =
            IntraPredictor.predict(
                reconstructed, paddedWidth, paddedHeight, block.x, block.y, block.size, mode, 128);
        long sad = 0;
        for (int row = 0; row < block.size; row++) {
          for (int column = 0; column < block.size; column++) {
            final int target = original[(block.y + row) * paddedWidth + block.x + column];
            sad += Math.abs(target - prediction[row * block.size + column]);
          }
        }
        if (sad < bestSad) {
          bestSad = sad;
          bestMode = mode;
        }
      }
      final int[] prediction =
          IntraPredictor.predict(
              reconstructed,
              paddedWidth,
              paddedHeight,
              block.x,
              block.y,
              block.size,
              bestMode,
              128);
      final double[] residual = new double[block.size * block.size];
      for (int row = 0; row < block.size; row++) {
        for (int column = 0; column < block.size; column++) {
          final int target = original[(block.y + row) * paddedWidth + block.x + column];
          final int predicted = prediction[row * block.size + column];
          residual[row * block.size + column] = target - predicted;
        }
      }
      final double[] transformed = DiscreteCosineTransform.forward2D(residual, block.size);
      final int[] quantized = ScalarQuantizer.quantize(transformed, quantizationStep);
      ExampleStreams.writeVarint(varints, block.x);
      ExampleStreams.writeVarint(varints, block.y);
      ExampleStreams.writeVarint(varints, block.size);
      ExampleStreams.writeVarint(varints, bestMode);
      for (final int coefficient : quantized) {
        ExampleStreams.writeVarint(varints, coefficient);
      }
      reconstructBlock(
          reconstructed, paddedWidth, paddedHeight, block, bestMode, quantized, quantizationStep);
    }
    final byte[] varintData = varints.toByteArray();
    final byte[] compressed = ExampleStreams.encode(new RangeCodec(), varintData);
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBytes(MAGIC);
    new UnsignedInteger(width, 16).writeTo(output);
    new UnsignedInteger(height, 16).writeTo(output);
    new Decimal(quantizationStep).writeTo(output);
    new UnsignedInteger(varintData.length, 32).writeTo(output);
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
      throw new IllegalArgumentException("Invalid VVC example stream.");
    }
    final int width = (int) new UnsignedInteger(16).readFrom(input).value();
    final int height = (int) new UnsignedInteger(16).readFrom(input).value();
    final double quantizationStep = new Decimal().readFrom(input).doubleValue();
    final int varintLength = (int) new UnsignedInteger(32).readFrom(input).value();
    final int compressedLength = (int) new UnsignedInteger(32).readFrom(input).value();
    if (width <= 0 || height <= 0) {
      throw new IllegalArgumentException("Invalid VVC example dimensions.");
    }
    final byte[] compressed = new byte[compressedLength];
    input.readBytes(compressed, 0, compressedLength);
    final byte[] varintData = ExampleStreams.decode(new RangeCodec(), compressed, varintLength);
    final int paddedWidth = pad(width);
    final int paddedHeight = pad(height);
    final int[] reconstructed = new int[paddedWidth * paddedHeight];
    java.util.Arrays.fill(reconstructed, 128);
    final int[] position = {0};
    final int blockCount = ExampleStreams.readVarint(varintData, position);
    for (int blockIndex = 0; blockIndex < blockCount; blockIndex++) {
      final int x = ExampleStreams.readVarint(varintData, position);
      final int y = ExampleStreams.readVarint(varintData, position);
      final int size = ExampleStreams.readVarint(varintData, position);
      final int mode = ExampleStreams.readVarint(varintData, position);
      final int[] quantized = new int[size * size];
      for (int coefficient = 0; coefficient < quantized.length; coefficient++) {
        quantized[coefficient] = ExampleStreams.readVarint(varintData, position);
      }
      reconstructBlock(
          reconstructed,
          paddedWidth,
          paddedHeight,
          new Quadtree.Block(x, y, size),
          mode,
          quantized,
          quantizationStep);
    }
    LoopFilter.deblock(
        reconstructed, paddedWidth, paddedHeight, MINIMUM_BLOCK, LOOP_FILTER_THRESHOLD);
    final int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) {
      System.arraycopy(reconstructed, y * paddedWidth, pixels, y * width, width);
    }
    return pixels;
  }

  private static void reconstructBlock(
      final int[] reconstructed,
      final int width,
      final int height,
      final Quadtree.Block block,
      final int mode,
      final int[] quantized,
      final double quantizationStep) {
    final int[] prediction =
        IntraPredictor.predict(
            reconstructed, width, height, block.x, block.y, block.size, mode, 128);
    final double[] coefficients = ScalarQuantizer.dequantize(quantized, quantizationStep);
    final double[] residual = DiscreteCosineTransform.inverse2D(coefficients, block.size);
    for (int row = 0; row < block.size; row++) {
      for (int column = 0; column < block.size; column++) {
        final int index = row * block.size + column;
        final int value = (int) Math.round(prediction[index] + residual[index]);
        reconstructed[(block.y + row) * width + block.x + column] =
            Math.max(0, Math.min(255, value));
      }
    }
  }

  private static double blockVariance(
      final int[] frame, final int width, final Quadtree.Block block) {
    double sum = 0.0;
    double sumSquares = 0.0;
    final int count = block.size * block.size;
    for (int row = 0; row < block.size; row++) {
      for (int column = 0; column < block.size; column++) {
        final double value = frame[(block.y + row) * width + block.x + column];
        sum += value;
        sumSquares += value * value;
      }
    }
    final double mean = sum / count;
    return sumSquares / count - mean * mean;
  }

  private static int[] padFrame(
      final int width,
      final int height,
      final int[] pixels,
      final int paddedWidth,
      final int paddedHeight) {
    final int[] result = new int[paddedWidth * paddedHeight];
    for (int y = 0; y < paddedHeight; y++) {
      for (int x = 0; x < paddedWidth; x++) {
        result[y * paddedWidth + x] =
            pixels[Math.min(height - 1, y) * width + Math.min(width - 1, x)];
      }
    }
    return result;
  }

  private static int pad(final int size) {
    return ((size + MAXIMUM_BLOCK - 1) / MAXIMUM_BLOCK) * MAXIMUM_BLOCK;
  }

  private static void validate(final int width, final int height, final int[] pixels) {
    if (width <= 0 || height <= 0 || pixels == null || pixels.length != width * height) {
      throw new IllegalArgumentException("Invalid VVC example image dimensions.");
    }
  }
}

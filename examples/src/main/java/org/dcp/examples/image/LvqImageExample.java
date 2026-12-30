/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Grayscale image compression using the adaptive LVQ codebook scheme from the MLL project, with
 * codebook and index payloads written through DCP bit streams.
 */
public final class LvqImageExample {

  private LvqImageExample() {}

  public static int[] sampleImage(final int width, final int height) {
    final int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final int dx = x - width / 2;
        final int dy = y - height / 2;
        final int ring = Math.abs(dx * dx + dy * dy - 100) < 40 ? 90 : 0;
        final int value = 30 + (x * 120) / width + (y * 80) / height + ring;
        pixels[y * width + x] = Math.max(0, Math.min(255, value));
      }
    }
    return pixels;
  }

  public static byte[] encode(
      final int width,
      final int height,
      final int[] pixels,
      final int blockSize,
      final int codeCount,
      final int passes) {
    if (width <= 0 || height <= 0 || width % blockSize != 0 || height % blockSize != 0) {
      throw new IllegalArgumentException("Image dimensions must be multiples of block size.");
    }
    final int blocksH = height / blockSize;
    final int blocksW = width / blockSize;
    final int blockCount = blocksH * blocksW;
    final int dimension = blockSize * blockSize;
    if (codeCount < 1 || codeCount > 256 || blockCount < 1) {
      throw new IllegalArgumentException("Invalid LVQ parameters.");
    }
    final double[][] blocks = new double[blockCount][dimension];
    for (int by = 0; by < blocksH; by++) {
      for (int bx = 0; bx < blocksW; bx++) {
        final int blockIndex = by * blocksW + bx;
        for (int y = 0; y < blockSize; y++) {
          for (int x = 0; x < blockSize; x++) {
            blocks[blockIndex][y * blockSize + x] =
                pixels[(by * blockSize + y) * width + bx * blockSize + x];
          }
        }
      }
    }
    final int actualCodes = Math.min(codeCount, blockCount);
    final double[][] codebook = new double[actualCodes][dimension];
    for (int code = 0; code < actualCodes; code++) {
      final int sample = (int) (((long) code * blockCount) / actualCodes);
      System.arraycopy(blocks[sample], 0, codebook[code], 0, dimension);
    }
    final double learningRate = 0.15;
    for (int pass = 0; pass < passes; pass++) {
      for (int blockIndex = 0; blockIndex < blockCount; blockIndex++) {
        final double[] block = blocks[blockIndex];
        int winner = 0;
        double bestDistance = distance(block, codebook[0]);
        for (int code = 1; code < actualCodes; code++) {
          final double candidate = distance(block, codebook[code]);
          if (candidate < bestDistance) {
            bestDistance = candidate;
            winner = code;
          }
        }
        final double[] weights = codebook[winner];
        for (int dim = 0; dim < dimension; dim++) {
          final double difference = block[dim] - weights[dim];
          weights[dim] += learningRate * difference / (1.0 + 0.5 * Math.abs(difference) / 255.0);
        }
      }
    }
    final int bitsPerIndex =
        actualCodes <= 1 ? 1 : 32 - Integer.numberOfLeadingZeros(actualCodes - 1);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      new UnsignedInteger(width, 16).writeTo(output);
      new UnsignedInteger(height, 16).writeTo(output);
      new UnsignedInteger(blockSize, 8).writeTo(output);
      new UnsignedInteger(actualCodes, 8).writeTo(output);
      for (final double[] vector : codebook) {
        for (final double value : vector) {
          new UnsignedInteger(clamp(value), 8).writeTo(output);
        }
      }
      for (final double[] block : blocks) {
        int winner = 0;
        double bestDistance = distance(block, codebook[0]);
        for (int code = 1; code < actualCodes; code++) {
          final double candidate = distance(block, codebook[code]);
          if (candidate < bestDistance) {
            bestDistance = candidate;
            winner = code;
          }
        }
        new UnsignedInteger(winner, bitsPerIndex).writeTo(output);
      }
      return output.toByteArray();
    }
  }

  public static int[] decode(final byte[] encoded) {
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final int width = (int) new UnsignedInteger(16).readFrom(input).value();
    final int height = (int) new UnsignedInteger(16).readFrom(input).value();
    final int blockSize = (int) new UnsignedInteger(8).readFrom(input).value();
    final int codeCount = (int) new UnsignedInteger(8).readFrom(input).value();
    if (codeCount < 1 || blockSize < 1 || width % blockSize != 0 || height % blockSize != 0) {
      throw new IllegalArgumentException("Invalid LVQ header.");
    }
    final int dimension = blockSize * blockSize;
    final double[][] codebook = new double[codeCount][dimension];
    for (int code = 0; code < codeCount; code++) {
      for (int dim = 0; dim < dimension; dim++) {
        codebook[code][dim] = new UnsignedInteger(8).readFrom(input).value();
      }
    }
    final int bitsPerIndex = codeCount <= 1 ? 1 : 32 - Integer.numberOfLeadingZeros(codeCount - 1);
    final int blocksW = width / blockSize;
    final int blocksH = height / blockSize;
    final int[] pixels = new int[width * height];
    for (int by = 0; by < blocksH; by++) {
      for (int bx = 0; bx < blocksW; bx++) {
        final int code = (int) new UnsignedInteger(bitsPerIndex).readFrom(input).value();
        if (code >= codeCount) throw new IllegalArgumentException("LVQ index out of range.");
        final double[] vector = codebook[code];
        for (int y = 0; y < blockSize; y++) {
          for (int x = 0; x < blockSize; x++) {
            pixels[(by * blockSize + y) * width + bx * blockSize + x] =
                (int) Math.round(vector[y * blockSize + x]);
          }
        }
      }
    }
    return pixels;
  }

  public static double psnr(final int[] original, final int[] reconstructed) {
    if (original.length != reconstructed.length) {
      throw new IllegalArgumentException("Image sizes must match.");
    }
    double error = 0.0;
    for (int index = 0; index < original.length; index++) {
      final double difference = original[index] - reconstructed[index];
      error += difference * difference;
    }
    final double mse = error / original.length;
    return mse == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10((255.0 * 255.0) / mse);
  }

  private static double distance(final double[] first, final double[] second) {
    double sum = 0.0;
    for (int index = 0; index < first.length; index++) {
      final double difference = first[index] - second[index];
      sum += difference * difference;
    }
    return Math.sqrt(sum);
  }

  private static int clamp(final double value) {
    return Math.max(0, Math.min(255, (int) Math.round(value)));
  }

  public static void main(final String[] args) {
    final int width = 64;
    final int height = 48;
    final int[] pixels = sampleImage(width, height);
    final byte[] encoded = encode(width, height, pixels, 4, 32, 4);
    final int[] decoded = decode(encoded);
    System.out.printf(
        "LVQ image %dx%d -> %d bytes (raw %d bytes), PSNR=%.2f dB%n",
        width, height, encoded.length, pixels.length, psnr(pixels, decoded));
  }
}

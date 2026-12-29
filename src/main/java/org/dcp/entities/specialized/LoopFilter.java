/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Simple low-pass deblocking filter across block boundaries for grayscale frames. */
public final class LoopFilter {

  private LoopFilter() {}

  public static void deblock(
      final int[] frame,
      final int width,
      final int height,
      final int blockSize,
      final int threshold) {
    if (frame == null || width <= 0 || height <= 0 || frame.length != width * height) {
      throw new IllegalArgumentException("Invalid loop filter frame.");
    }
    if (blockSize < 1) throw new IllegalArgumentException("Block size must be positive.");
    if (threshold <= 0) return;
    for (int y = 0; y < height; y++) {
      for (int x = blockSize; x < width; x += blockSize) {
        final int leftIndex = y * width + x - 1;
        final int rightIndex = y * width + x;
        smooth(frame, leftIndex, rightIndex, threshold);
      }
    }
    for (int y = blockSize; y < height; y += blockSize) {
      for (int x = 0; x < width; x++) {
        final int topIndex = (y - 1) * width + x;
        final int bottomIndex = y * width + x;
        smooth(frame, topIndex, bottomIndex, threshold);
      }
    }
  }

  private static void smooth(
      final int[] frame, final int firstIndex, final int secondIndex, final int threshold) {
    final int first = frame[firstIndex];
    final int second = frame[secondIndex];
    if (Math.abs(first - second) <= threshold) {
      frame[firstIndex] = (3 * first + second + 2) / 4;
      frame[secondIndex] = (3 * second + first + 2) / 4;
    }
  }
}

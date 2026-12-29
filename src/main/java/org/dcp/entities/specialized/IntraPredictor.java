/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Simple intra prediction modes for square grayscale blocks. */
public final class IntraPredictor {

  public static final int DC = 0;
  public static final int PLANAR = 1;
  public static final int VERTICAL = 2;
  public static final int HORIZONTAL = 3;
  public static final int MODE_COUNT = 4;

  private IntraPredictor() {}

  public static int[] predict(
      final int[] frame,
      final int width,
      final int height,
      final int x,
      final int y,
      final int blockSize,
      final int mode,
      final int fallback) {
    validate(frame, width, height, x, y, blockSize, mode);
    final int[] prediction = new int[blockSize * blockSize];
    final int[] top = new int[blockSize];
    final int[] left = new int[blockSize];
    boolean hasTop = false;
    boolean hasLeft = false;
    int sum = 0;
    int count = 0;
    if (y > 0) {
      hasTop = true;
      for (int index = 0; index < blockSize; index++) {
        top[index] = frame[(y - 1) * width + x + index];
        sum += top[index];
        count++;
      }
    }
    if (x > 0) {
      hasLeft = true;
      for (int index = 0; index < blockSize; index++) {
        left[index] = frame[(y + index) * width + x - 1];
        sum += left[index];
        count++;
      }
    }
    final int dc = count == 0 ? fallback : (sum + count / 2) / count;
    for (int row = 0; row < blockSize; row++) {
      for (int column = 0; column < blockSize; column++) {
        final int value;
        switch (mode) {
          case DC:
            value = dc;
            break;
          case PLANAR:
            if (hasTop && hasLeft) {
              value = (top[column] + left[row]) / 2;
            } else if (hasTop) {
              value = top[column];
            } else if (hasLeft) {
              value = left[row];
            } else {
              value = fallback;
            }
            break;
          case VERTICAL:
            value = hasTop ? top[column] : fallback;
            break;
          case HORIZONTAL:
            value = hasLeft ? left[row] : fallback;
            break;
          default:
            throw new IllegalArgumentException("Unknown intra prediction mode: " + mode);
        }
        prediction[row * blockSize + column] = Math.max(0, Math.min(255, value));
      }
    }
    return prediction;
  }

  private static void validate(
      final int[] frame,
      final int width,
      final int height,
      final int x,
      final int y,
      final int blockSize,
      final int mode) {
    if (frame == null || width <= 0 || height <= 0 || frame.length != width * height) {
      throw new IllegalArgumentException("Invalid intra prediction frame.");
    }
    if (blockSize < 1 || x < 0 || y < 0 || x + blockSize > width || y + blockSize > height) {
      throw new IllegalArgumentException("Invalid intra prediction block bounds.");
    }
    if (mode < 0 || mode >= MODE_COUNT) {
      throw new IllegalArgumentException("Unknown intra prediction mode: " + mode);
    }
  }
}

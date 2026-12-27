/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Block translation motion predictor for 8-bit frames. */
public final class MotionPredictor {

  private MotionPredictor() {}

  public static int[] findBestTranslation(
      final byte[] previous,
      final byte[] current,
      final int width,
      final int height,
      final int searchRadius) {
    validateFrames(previous, current, width, height);
    if (searchRadius < 0) {
      throw new IllegalArgumentException(
          String.format("Search radius cannot be negative: %d", searchRadius));
    }
    int bestDx = 0;
    int bestDy = 0;
    long bestSad = Long.MAX_VALUE;
    for (int dy = -searchRadius; dy <= searchRadius; dy++) {
      for (int dx = -searchRadius; dx <= searchRadius; dx++) {
        long sad = 0;
        int compared = 0;
        for (int y = 0; y < height; y++) {
          final int sourceY = y - dy;
          if (sourceY < 0 || sourceY >= height) continue;
          for (int x = 0; x < width; x++) {
            final int sourceX = x - dx;
            if (sourceX < 0 || sourceX >= width) continue;
            sad +=
                Math.abs(
                    (current[y * width + x] & 0xFF) - (previous[sourceY * width + sourceX] & 0xFF));
            compared++;
          }
        }
        if (compared > 0 && sad < bestSad) {
          bestSad = sad;
          bestDx = dx;
          bestDy = dy;
        }
      }
    }
    return new int[] {bestDx, bestDy};
  }

  public static byte[] predict(
      final byte[] previous, final int width, final int height, final int dx, final int dy) {
    validateFrame(previous, width, height);
    final byte[] prediction = new byte[width * height];
    for (int y = 0; y < height; y++) {
      final int sourceY = y - dy;
      if (sourceY < 0 || sourceY >= height) continue;
      for (int x = 0; x < width; x++) {
        final int sourceX = x - dx;
        if (sourceX < 0 || sourceX >= width) continue;
        prediction[y * width + x] = previous[sourceY * width + sourceX];
      }
    }
    return prediction;
  }

  public static byte[] residual(
      final byte[] previous,
      final byte[] current,
      final int width,
      final int height,
      final int dx,
      final int dy) {
    validateFrames(previous, current, width, height);
    final byte[] prediction = predict(previous, width, height, dx, dy);
    final byte[] residual = new byte[current.length];
    for (int index = 0; index < current.length; index++) {
      residual[index] = (byte) ((current[index] - prediction[index]) & 0xFF);
    }
    return residual;
  }

  public static byte[] reconstruct(
      final byte[] previous,
      final byte[] residual,
      final int width,
      final int height,
      final int dx,
      final int dy) {
    validateFrames(previous, residual, width, height);
    final byte[] prediction = predict(previous, width, height, dx, dy);
    final byte[] reconstructed = new byte[residual.length];
    for (int index = 0; index < residual.length; index++) {
      reconstructed[index] = (byte) (prediction[index] + residual[index]);
    }
    return reconstructed;
  }

  private static void validateFrame(final byte[] frame, final int width, final int height) {
    if (frame == null || width <= 0 || height <= 0 || frame.length != width * height) {
      throw new IllegalArgumentException("Invalid frame dimensions or length.");
    }
  }

  private static void validateFrames(
      final byte[] first, final byte[] second, final int width, final int height) {
    validateFrame(first, width, height);
    validateFrame(second, width, height);
  }
}

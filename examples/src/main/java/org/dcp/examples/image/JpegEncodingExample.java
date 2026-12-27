/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

/** Encodes a grayscale test image as a baseline JPEG. */
public final class JpegEncodingExample {

  private JpegEncodingExample() {}

  public static int[] sampleGrayscale(final int width, final int height) {
    final int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final int dx = x - width / 2;
        final int dy = y - height / 2;
        final int circle = dx * dx + dy * dy < 64 ? 80 : 0;
        pixels[y * width + x] =
            Math.max(0, Math.min(255, 60 + (x * 160) / width + (y * 60) / height + circle));
      }
    }
    return pixels;
  }

  public static void main(final String[] args) {
    final int width = 64;
    final int height = 48;
    final int[] pixels = sampleGrayscale(width, height);
    final byte[] jpeg = JpegEncoder.encode(width, height, pixels);
    System.out.printf(
        "JPEG encoded %dx%d grayscale pixels -> %d bytes (raw %d bytes)%n",
        width, height, jpeg.length, pixels.length);
  }
}

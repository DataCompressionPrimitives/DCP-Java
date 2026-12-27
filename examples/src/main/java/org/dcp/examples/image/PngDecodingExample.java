/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

/** Decodes a real PNG image exercising all PNG scanline filters. */
public final class PngDecodingExample {

  private PngDecodingExample() {}

  public static int[] sampleImage(final int width, final int height) {
    final int[] pixels = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final int r = (x * 255) / Math.max(1, width - 1);
        final int g = (y * 255) / Math.max(1, height - 1);
        final int b = ((x + y) * 255) / Math.max(1, width + height - 2);
        pixels[y * width + x] = (r << 16) | (g << 8) | b;
      }
    }
    return pixels;
  }

  public static void main(final String[] args) {
    final int width = 16;
    final int height = 12;
    final int[] pixels = sampleImage(width, height);
    final byte[] png = PngWriter.writeRgb(width, height, pixels, new int[] {0, 1, 2, 3, 4});
    final PngDecoder.Image decoded = PngDecoder.decode(png);
    boolean match = decoded.width == width && decoded.height == height;
    for (int index = 0; match && index < pixels.length; index++) {
      match = (decoded.argb[index] & 0xFFFFFF) == pixels[index];
    }
    System.out.printf(
        "PNG decoded %dx%d RGB (%d bytes), pixels match=%s%n",
        decoded.width, decoded.height, png.length, match);
  }
}

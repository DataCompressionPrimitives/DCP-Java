/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/** Helpers for loading the public dataset fixtures under examples/src/test/resources/public. */
public final class PublicDatasetSupport {

  private PublicDatasetSupport() {}

  public static byte[] readResource(final String path) throws IOException {
    final InputStream input = PublicDatasetSupport.class.getResourceAsStream(path);
    if (input == null) {
      throw new IOException("Missing test resource: " + path);
    }
    try {
      final ByteArrayOutputStream output = new ByteArrayOutputStream();
      final byte[] buffer = new byte[4096];
      int count;
      while ((count = input.read(buffer)) >= 0) {
        output.write(buffer, 0, count);
      }
      return output.toByteArray();
    } finally {
      input.close();
    }
  }

  public static BufferedImage readImage(final byte[] encoded) throws IOException {
    final BufferedImage image = ImageIO.read(new ByteArrayInputStream(encoded));
    if (image == null) {
      throw new IOException("ImageIO could not decode image bytes.");
    }
    return image;
  }

  public static int[] grayscale(final BufferedImage image) {
    final int width = image.getWidth();
    final int height = image.getHeight();
    final int[] gray = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final int rgb = image.getRGB(x, y);
        final int r = (rgb >>> 16) & 0xFF;
        final int g = (rgb >>> 8) & 0xFF;
        final int b = rgb & 0xFF;
        gray[y * width + x] = (299 * r + 587 * g + 114 * b + 500) / 1000;
      }
    }
    return gray;
  }

  public static int[] sampleCrop(
      final int[] source,
      final int sourceWidth,
      final int sourceHeight,
      final int targetWidth,
      final int targetHeight,
      final int offsetX,
      final int offsetY) {
    final int[] result = new int[targetWidth * targetHeight];
    for (int y = 0; y < targetHeight; y++) {
      for (int x = 0; x < targetWidth; x++) {
        final int sx = Math.min(sourceWidth - 1, Math.max(0, offsetX + x));
        final int sy = Math.min(sourceHeight - 1, Math.max(0, offsetY + y));
        result[y * targetWidth + x] = source[sy * sourceWidth + sx];
      }
    }
    return result;
  }
}

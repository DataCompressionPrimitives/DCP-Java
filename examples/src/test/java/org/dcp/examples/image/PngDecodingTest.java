/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import org.dcp.examples.PublicDatasetSupport;
import org.junit.Test;

public class PngDecodingTest {

  @Test
  public void testDecodeRealPngWithAllFilters() {
    final int width = 20;
    final int height = 20;
    final int[] pixels = PngDecodingExample.sampleImage(width, height);
    final byte[] png = PngWriter.writeRgb(width, height, pixels, new int[] {0, 1, 2, 3, 4});
    final PngDecoder.Image image = PngDecoder.decode(png);
    assertEquals(width, image.width);
    assertEquals(height, image.height);
    for (int index = 0; index < pixels.length; index++) {
      assertEquals(pixels[index], image.argb[index] & 0xFFFFFF);
      assertEquals(0xFF, image.argb[index] >>> 24);
    }
    assertTrue(png.length > 8);
  }

  @Test
  public void testRejectInvalidPng() {
    try {
      PngDecoder.decode(new byte[] {1, 2, 3});
      org.junit.Assert.fail("Should reject truncated PNG");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testDecodeExistingPublicPngSuiteImage() throws Exception {
    final byte[] png = PublicDatasetSupport.readResource("/public/pngsuite/basn2c08.png");
    final PngDecoder.Image decoded = PngDecoder.decode(png);
    final BufferedImage reference = PublicDatasetSupport.readImage(png);
    assertEquals(reference.getWidth(), decoded.width);
    assertEquals(reference.getHeight(), decoded.height);
    for (int y = 0; y < decoded.height; y++) {
      for (int x = 0; x < decoded.width; x++) {
        assertEquals(
            reference.getRGB(x, y) & 0xFFFFFF, decoded.argb[y * decoded.width + x] & 0xFFFFFF);
      }
    }
  }
}

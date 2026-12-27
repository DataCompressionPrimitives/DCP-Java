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

public class LvqImageTest {

  @Test
  public void testLvqImageCompressionRoundTrip() {
    final int width = 64;
    final int height = 48;
    final int[] pixels = LvqImageExample.sampleImage(width, height);
    final byte[] encoded = LvqImageExample.encode(width, height, pixels, 4, 32, 4);
    final int[] decoded = LvqImageExample.decode(encoded);
    assertEquals(pixels.length, decoded.length);
    final double psnr = LvqImageExample.psnr(pixels, decoded);
    assertTrue("PSNR too low: " + psnr, psnr > 20.0);
    assertTrue("Expected LVQ image compression", encoded.length < pixels.length / 2);
  }

  @Test
  public void testLvqOnExistingPublicJpegImage() throws Exception {
    final BufferedImage image =
        PublicDatasetSupport.readImage(
            PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg"));
    final int[] gray = PublicDatasetSupport.grayscale(image);
    final int width = 64;
    final int height = 48;
    final int[] pixels =
        PublicDatasetSupport.sampleCrop(
            gray, image.getWidth(), image.getHeight(), width, height, 20, 10);
    final byte[] encoded = LvqImageExample.encode(width, height, pixels, 4, 32, 4);
    final int[] decoded = LvqImageExample.decode(encoded);
    final double psnr = LvqImageExample.psnr(pixels, decoded);
    assertTrue("Public-image LVQ PSNR too low: " + psnr, psnr > 18.0);
    assertTrue(encoded.length < pixels.length / 2);
  }
}

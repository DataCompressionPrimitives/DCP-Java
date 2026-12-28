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

public class Jpeg2000EncodingTest {

  @Test
  public void testWaveletJpeg2000StyleRoundTripAndCompression() {
    final int width = 64;
    final int height = 48;
    final int[] pixels = JpegEncodingExample.sampleGrayscale(width, height);
    final byte[] encoded = Jpeg2000Encoder.encode(width, height, pixels, 3, 6.0);
    final int[] decoded = Jpeg2000Encoder.decode(encoded);
    assertEquals(pixels.length, decoded.length);
    final double psnr = Jpeg2000Example.psnr(pixels, decoded);
    assertTrue("JPEG 2000 example PSNR too low: " + psnr, psnr > 25.0);
    assertTrue("Expected wavelet image compression", encoded.length < pixels.length);
  }

  @Test
  public void testWaveletJpeg2000StyleOnPublicImage() throws Exception {
    final BufferedImage image =
        PublicDatasetSupport.readImage(
            PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg"));
    final int[] gray = PublicDatasetSupport.grayscale(image);
    final int width = 64;
    final int height = 48;
    final int[] pixels =
        PublicDatasetSupport.sampleCrop(
            gray, image.getWidth(), image.getHeight(), width, height, 20, 10);
    final byte[] encoded = Jpeg2000Encoder.encode(width, height, pixels, 3, 8.0);
    final int[] decoded = Jpeg2000Encoder.decode(encoded);
    final double psnr = Jpeg2000Example.psnr(pixels, decoded);
    assertTrue("Public-image JPEG 2000 PSNR too low: " + psnr, psnr > 20.0);
    assertTrue(encoded.length < pixels.length);
  }
}

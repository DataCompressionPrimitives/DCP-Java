/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import org.dcp.examples.PublicDatasetSupport;
import org.dcp.examples.image.JpegEncodingExample;
import org.junit.Test;

public class VvcFrameEncodingTest {

  @Test
  public void testVvcStyleIntraFrameRoundTripAndCompression() {
    final int width = 64;
    final int height = 48;
    final int[] pixels = JpegEncodingExample.sampleGrayscale(width, height);
    final byte[] encoded = VvcFrameCodec.encode(width, height, pixels, 6.0);
    final int[] decoded = VvcFrameCodec.decode(encoded);
    assertEquals(pixels.length, decoded.length);
    final double psnr = VvcFrameExample.psnr(pixels, decoded);
    assertTrue("VVC example PSNR too low: " + psnr, psnr > 25.0);
    assertTrue("Expected VVC example compression", encoded.length < pixels.length);
  }

  @Test
  public void testVvcStyleIntraFrameOnPublicImage() throws Exception {
    final BufferedImage image =
        PublicDatasetSupport.readImage(
            PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg"));
    final int[] gray = PublicDatasetSupport.grayscale(image);
    final int width = 64;
    final int height = 48;
    final int[] pixels =
        PublicDatasetSupport.sampleCrop(
            gray, image.getWidth(), image.getHeight(), width, height, 20, 10);
    final byte[] encoded = VvcFrameCodec.encode(width, height, pixels, 8.0);
    final int[] decoded = VvcFrameCodec.decode(encoded);
    final double psnr = VvcFrameExample.psnr(pixels, decoded);
    assertTrue("Public-image VVC PSNR too low: " + psnr, psnr > 20.0);
    assertTrue(encoded.length < pixels.length);
  }
}

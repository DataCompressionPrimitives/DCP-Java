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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.dcp.examples.PublicDatasetSupport;
import org.junit.Test;

public class JpegEncodingTest {

  @Test
  public void testBaselineJpegIsReadableByImageIo() throws Exception {
    final int width = 64;
    final int height = 48;
    final int[] pixels = JpegEncodingExample.sampleGrayscale(width, height);
    final byte[] jpeg = JpegEncoder.encode(width, height, pixels);
    assertEquals((byte) 0xFF, jpeg[0]);
    assertEquals((byte) 0xD8, jpeg[1]);
    assertEquals((byte) 0xFF, jpeg[jpeg.length - 2]);
    assertEquals((byte) 0xD9, jpeg[jpeg.length - 1]);
    assertTrue(jpeg.length < pixels.length);

    final BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(jpeg));
    assertNotNull("ImageIO should decode the generated baseline JPEG", decoded);
    assertEquals(width, decoded.getWidth());
    assertEquals(height, decoded.getHeight());
    long error = 0;
    int count = 0;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final int expected = pixels[y * width + x];
        final int actual = decoded.getRaster().getSample(x, y, 0);
        error += Math.abs(expected - actual);
        count++;
      }
    }
    final double meanError = (double) error / count;
    assertTrue("Mean absolute error too high: " + meanError, meanError < 12.0);
  }

  @Test
  public void testEncodeExistingPublicJpegAsGrayscale() throws Exception {
    final byte[] source = PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg");
    final BufferedImage original = PublicDatasetSupport.readImage(source);
    final int width = original.getWidth();
    final int height = original.getHeight();
    final int[] gray = PublicDatasetSupport.grayscale(original);
    final byte[] jpeg = JpegEncoder.encode(width, height, gray);
    final BufferedImage decoded = PublicDatasetSupport.readImage(jpeg);
    assertEquals(width, decoded.getWidth());
    assertEquals(height, decoded.getHeight());
    long error = 0;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        error += Math.abs(gray[y * width + x] - decoded.getRaster().getSample(x, y, 0));
      }
    }
    final double meanError = (double) error / gray.length;
    assertTrue("Existing-image JPEG error too high: " + meanError, meanError < 12.0);
    assertTrue("Expected JPEG compression over raw grayscale", jpeg.length < gray.length);
  }
}

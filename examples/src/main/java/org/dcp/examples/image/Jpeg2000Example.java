/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

import org.dcp.examples.ExampleMetrics;

/** Runs the simplified JPEG 2000-style wavelet image encoder. */
public final class Jpeg2000Example {

  private Jpeg2000Example() {}

  public static double psnr(final int[] original, final int[] reconstructed) {
    return ExampleMetrics.psnr(original, reconstructed);
  }

  public static void main(final String[] args) {
    final int width = 64;
    final int height = 48;
    final int[] pixels = JpegEncodingExample.sampleGrayscale(width, height);
    final byte[] encoded = Jpeg2000Encoder.encode(width, height, pixels, 3, 6.0);
    final int[] decoded = Jpeg2000Encoder.decode(encoded);
    System.out.printf(
        "JPEG 2000-style wavelet image %dx%d -> %d bytes (raw %d bytes), PSNR=%.2f dB%n",
        width, height, encoded.length, pixels.length, psnr(pixels, decoded));
  }
}

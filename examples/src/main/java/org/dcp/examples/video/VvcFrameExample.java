/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import org.dcp.examples.ExampleMetrics;
import org.dcp.examples.image.JpegEncodingExample;

/** Runs the simplified VVC-style intra frame codec. */
public final class VvcFrameExample {

  private VvcFrameExample() {}

  public static double psnr(final int[] original, final int[] reconstructed) {
    return ExampleMetrics.psnr(original, reconstructed);
  }

  public static void main(final String[] args) {
    final int width = 64;
    final int height = 48;
    final int[] pixels = JpegEncodingExample.sampleGrayscale(width, height);
    final byte[] encoded = VvcFrameCodec.encode(width, height, pixels, 6.0);
    final int[] decoded = VvcFrameCodec.decode(encoded);
    System.out.printf(
        "VVC-style intra frame %dx%d -> %d bytes (raw %d bytes), PSNR=%.2f dB%n",
        width, height, encoded.length, pixels.length, psnr(pixels, decoded));
  }
}

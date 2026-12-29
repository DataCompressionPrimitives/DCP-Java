/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import org.dcp.examples.image.JpegEncodingExample;

/** Runs the simplified VVC-style intra frame codec. */
public final class VvcFrameExample {

  private VvcFrameExample() {}

  public static double psnr(final int[] original, final int[] reconstructed) {
    double error = 0.0;
    for (int index = 0; index < original.length; index++) {
      final double difference = original[index] - reconstructed[index];
      error += difference * difference;
    }
    final double mse = error / original.length;
    return mse == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10((255.0 * 255.0) / mse);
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

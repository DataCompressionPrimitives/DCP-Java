/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.dcp.examples.PublicDatasetSupport;
import org.junit.Test;

public class Mp4BpFrameTest {

  @Test
  public void testBidirectionalAndPredictedFrameRoundTrip() {
    final List<byte[]> frames = new ArrayList<>();
    for (int frame = 0; frame < 8; frame++) {
      frames.add(Mp4BpFrameExample.sampleFrame(frame));
    }
    final byte[] encoded = Mp4BpFrameExample.encode(frames);
    final List<byte[]> decoded = Mp4BpFrameExample.decode(encoded);
    for (int index = 0; index < frames.size(); index++) {
      assertArrayEquals("Frame " + index, frames.get(index), decoded.get(index));
    }
    assertTrue("Expected video frame compression", encoded.length < frames.size() * 1024 / 2);
  }

  @Test
  public void testBpFramesFromPublicImagePan() throws Exception {
    final java.awt.image.BufferedImage image =
        PublicDatasetSupport.readImage(
            PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg"));
    final int[] gray = PublicDatasetSupport.grayscale(image);
    final List<byte[]> frames = new ArrayList<>();
    for (int frame = 0; frame < 8; frame++) {
      final int[] crop =
          PublicDatasetSupport.sampleCrop(
              gray, image.getWidth(), image.getHeight(), 32, 32, frame * 3, frame * 2);
      final byte[] bytes = new byte[crop.length];
      for (int index = 0; index < crop.length; index++) bytes[index] = (byte) crop[index];
      frames.add(bytes);
    }
    final byte[] encoded = Mp4BpFrameExample.encode(frames);
    final List<byte[]> decoded = Mp4BpFrameExample.decode(encoded);
    for (int index = 0; index < frames.size(); index++) {
      assertArrayEquals("Public image frame " + index, frames.get(index), decoded.get(index));
    }
    assertTrue("Expected compression for public image pan", encoded.length < 8192);
  }
}

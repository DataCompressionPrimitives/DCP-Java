/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.specialized;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.dcp.entities.specialized.BackgroundValueFinder;
import org.dcp.entities.specialized.ColorFormatConvertor;
import org.dcp.entities.specialized.MotionPredictor;
import org.dcp.entities.specialized.ShapeBinner;
import org.dcp.entities.specialized.StreamDeltaEncoder;
import org.dcp.entities.specialized.WaveGenerator;
import org.junit.Test;

public class SpecializedEncodingTest {

  @Test
  public void testColorFormatConvertor() {
    final byte[] rgb = {
      (byte) 255,
      0,
      0,
      0,
      (byte) 255,
      0,
      0,
      0,
      (byte) 255,
      (byte) 255,
      (byte) 255,
      (byte) 255,
      0,
      0,
      0,
      (byte) 123,
      (byte) 45,
      (byte) 200
    };
    final byte[] ycbcr = ColorFormatConvertor.rgbToYcbcr(rgb);
    final byte[] roundTripped = ColorFormatConvertor.ycbcrToRgb(ycbcr);
    for (int index = 0; index < rgb.length; index++) {
      assertTrue(Math.abs((rgb[index] & 0xFF) - (roundTripped[index] & 0xFF)) <= 3);
    }
    final byte[] gray = ColorFormatConvertor.rgbToGrayscale(rgb);
    assertEquals(6, gray.length);
    assertEquals((byte) 76, gray[0]);
    assertEquals((byte) 150, gray[1]);
    assertEquals((byte) 29, gray[2]);
    assertEquals((byte) 255, gray[3]);
    assertEquals((byte) 0, gray[4]);
    try {
      ColorFormatConvertor.rgbToYcbcr(new byte[] {1, 2});
      fail("Should reject non-multiple RGB length");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testWaveGenerator() {
    final double[] sine = WaveGenerator.generateSine(8, 1.0, 8.0, 1.0);
    assertEquals(8, sine.length);
    for (int index = 0; index < 8; index++) {
      assertEquals(Math.sin(2.0 * Math.PI * index / 8.0), sine[index], 1e-9);
    }
    final double[] square = WaveGenerator.generateSquare(8, 1.0, 8.0, 1.0);
    assertEquals(1.0, square[0], 0);
    assertEquals(1.0, square[3], 0);
    assertEquals(-1.0, square[4], 0);
    final double[] triangle = WaveGenerator.generateTriangle(8, 1.0, 8.0, 1.0);
    assertEquals(-1.0, triangle[0], 1e-9);
    assertEquals(0.0, triangle[2], 1e-9);
    assertEquals(1.0, triangle[4], 1e-9);
    try {
      WaveGenerator.generateSine(-1, 1.0, 8.0, 1.0);
      fail("Should reject negative samples");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testMotionPredictor() {
    final int width = 8;
    final int height = 8;
    final byte[] previous = new byte[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        previous[y * width + x] = (byte) ((x * 17 + y * 31 + x * y * 7) & 0xFF);
      }
    }
    final byte[] current = new byte[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 2; x < width; x++) {
        current[y * width + x] = previous[y * width + x - 2];
      }
    }
    final int[] translation =
        MotionPredictor.findBestTranslation(previous, current, width, height, 2);
    assertEquals(2, translation[0]);
    assertEquals(0, translation[1]);
    final byte[] prediction = MotionPredictor.predict(previous, width, height, 2, 0);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        assertEquals(current[y * width + x], prediction[y * width + x]);
      }
    }
    final byte[] residual = MotionPredictor.residual(previous, current, width, height, 1, -1);
    assertArrayEquals(
        current, MotionPredictor.reconstruct(previous, residual, width, height, 1, -1));
  }

  @Test
  public void testBackgroundValueFinder() {
    final byte[] frame = new byte[100];
    frame[10] = 1;
    frame[20] = 2;
    frame[30] = 2;
    assertEquals((byte) 0, BackgroundValueFinder.findBackgroundValue(frame));
    assertEquals(97, BackgroundValueFinder.countBackground(frame, (byte) 0));
    final int[] foreground = BackgroundValueFinder.findForegroundIndices(frame, (byte) 0);
    assertArrayEquals(new int[] {10, 20, 30}, foreground);
  }

  @Test
  public void testShapeBinner() {
    final int[] values = {0, 5, 9, 10, 15, 20, -5, 25};
    final int[] histogram = ShapeBinner.bin(values, 0, 20, 4);
    assertArrayEquals(new int[] {3, 2, 1, 2}, histogram);
    try {
      ShapeBinner.bin(values, 10, 0, 4);
      fail("Should reject maximum below minimum");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testStreamDeltaEncoder() {
    final byte[][] inputs = {
      new byte[0], new byte[] {1, 2, 3, 4, 5}, new byte[] {9, 9, 9, 9, 9}, new byte[256]
    };
    for (int index = 0; index < 256; index++) inputs[3][index] = (byte) index;
    for (final byte[] input : inputs) {
      assertArrayEquals(input, StreamDeltaEncoder.decode(StreamDeltaEncoder.encode(input)));
    }
    assertArrayEquals(new byte[] {1, 1, 1, 1, 1}, StreamDeltaEncoder.encode(inputs[1]));
    assertArrayEquals(new byte[] {9, 0, 0, 0, 0}, StreamDeltaEncoder.encode(inputs[2]));
  }
}

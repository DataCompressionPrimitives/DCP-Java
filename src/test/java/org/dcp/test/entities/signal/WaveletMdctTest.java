/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.signal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.dcp.entities.signal.DiscreteWaveletTransform;
import org.dcp.entities.signal.ModifiedDiscreteCosineTransform;
import org.junit.Test;

public class WaveletMdctTest {

  @Test
  public void testWaveletLiftingRoundTrips() {
    final double[][] signals = new double[4][];
    signals[0] = new double[2];
    signals[1] = new double[] {1.0, -2.0, 3.5, 0.25, -1.5, 4.0, 2.0, -0.75};
    signals[2] = new double[64];
    signals[3] = new double[18];
    for (int index = 0; index < signals[2].length; index++) {
      signals[2][index] = Math.sin(index * 0.21) + 0.1 * index;
    }
    for (int index = 0; index < signals[3].length; index++) {
      signals[3][index] = (index % 5) - 2.0;
    }
    for (final double[] signal : signals) {
      assertClose(
          signal,
          DiscreteWaveletTransform.haarInverse(DiscreteWaveletTransform.haarForward(signal)),
          1e-12);
      assertClose(
          signal,
          DiscreteWaveletTransform.lift53Inverse(DiscreteWaveletTransform.lift53Forward(signal)),
          1e-10);
      assertClose(
          signal,
          DiscreteWaveletTransform.lift97Inverse(DiscreteWaveletTransform.lift97Forward(signal)),
          1e-9);
    }
    try {
      DiscreteWaveletTransform.haarForward(new double[] {1, 2, 3});
      fail("Should reject odd wavelet length");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testMdctOverlapAddReconstruction() {
    final int block = 16;
    final int frameLength = block * 2;
    final int signalLength = block * 6;
    final double[] signal = new double[signalLength];
    for (int index = 0; index < signalLength; index++) {
      signal[index] = Math.sin(index * 0.17) + 0.5 * Math.cos(index * 0.071);
    }
    final double[] window = ModifiedDiscreteCosineTransform.sineWindow(frameLength);
    final double[] reconstructed = new double[signalLength + frameLength];
    for (int start = 0; start + frameLength <= signalLength; start += block) {
      final double[] frame = new double[frameLength];
      for (int index = 0; index < frameLength; index++) {
        frame[index] = signal[start + index] * window[index];
      }
      final double[] spectrum = ModifiedDiscreteCosineTransform.forward(frame);
      final double[] inverse = ModifiedDiscreteCosineTransform.inverse(spectrum);
      for (int index = 0; index < frameLength; index++) {
        reconstructed[start + index] += inverse[index] * window[index];
      }
    }
    for (int index = block * 2; index < signalLength - block * 2; index++) {
      assertEquals(signal[index], reconstructed[index], 1e-9);
    }
    assertTrue(ModifiedDiscreteCosineTransform.forward(new double[] {1, 2, 3, 4}).length == 2);
    try {
      ModifiedDiscreteCosineTransform.forward(new double[] {1, 2, 3});
      fail("Should reject odd MDCT frame");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  private static void assertClose(
      final double[] expected, final double[] actual, final double tolerance) {
    assertEquals(expected.length, actual.length);
    for (int index = 0; index < expected.length; index++) {
      assertEquals(expected[index], actual[index], tolerance);
    }
  }

  @Test
  public void testIntegerLiftingRoundTripAndFastMdctMatchesDirect() {
    final int[] ints = {1, -2, 3, 7, -5, 0, 12, -8};
    org.junit.Assert.assertArrayEquals(
        ints,
        DiscreteWaveletTransform.haarInverseInt(DiscreteWaveletTransform.haarForwardInt(ints)));
    org.junit.Assert.assertArrayEquals(
        ints,
        DiscreteWaveletTransform.lift53InverseInt(DiscreteWaveletTransform.lift53ForwardInt(ints)));
    final double[] frame = new double[32];
    for (int index = 0; index < frame.length; index++) {
      frame[index] = Math.sin(index * 0.19) + 0.3 * Math.cos(index * 0.07);
    }
    final double[] direct = ModifiedDiscreteCosineTransform.forward(frame);
    final double[] fast = ModifiedDiscreteCosineTransform.forwardFast(frame);
    for (int index = 0; index < direct.length; index++) {
      assertEquals(direct[index], fast[index], 1e-8);
    }
    final double[] directInverse = ModifiedDiscreteCosineTransform.inverse(direct);
    final double[] fastInverse = ModifiedDiscreteCosineTransform.inverseFast(fast);
    for (int index = 0; index < directInverse.length; index++) {
      assertEquals(directInverse[index], fastInverse[index], 1e-8);
    }
    final double[] nonPowerFrame = new double[12];
    for (int index = 0; index < nonPowerFrame.length; index++) nonPowerFrame[index] = index;
    final double[] nonPowerDirect = ModifiedDiscreteCosineTransform.forward(nonPowerFrame);
    final double[] nonPowerFast = ModifiedDiscreteCosineTransform.forwardFast(nonPowerFrame);
    for (int index = 0; index < nonPowerDirect.length; index++) {
      assertEquals(nonPowerDirect[index], nonPowerFast[index], 1e-9);
    }
  }
}

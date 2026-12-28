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

import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.signal.DiscreteCosineTransform;
import org.dcp.entities.signal.FastFourierTransform;
import org.dcp.entities.specialized.PredictiveFilter;
import org.junit.Test;

public class SignalMathTest {

  @Test
  public void testFastFourierTransformRoundTripAndImpulse() {
    final double[] real = {1, 0, 0, 0, 0, 0, 0, 0};
    final double[] imaginary = new double[8];
    FastFourierTransform.forward(real, imaginary);
    for (int index = 0; index < 8; index++) {
      assertEquals(1.0, real[index], 1e-9);
      assertEquals(0.0, imaginary[index], 1e-9);
    }
    FastFourierTransform.inverse(real, imaginary);
    assertEquals(1.0, real[0], 1e-9);
    assertEquals(0.0, real[1], 1e-9);
    assertEquals(0.0, real[7], 1e-9);
    assertEquals(0.0, imaginary[0], 1e-9);

    final double[] samplesReal = {0.25, -0.5, 1.0, 0.75, -0.25, 0.5, 0.0, -1.0};
    final double[] samplesImaginary = new double[8];
    final double[] original = samplesReal.clone();
    FastFourierTransform.forward(samplesReal, samplesImaginary);
    FastFourierTransform.inverse(samplesReal, samplesImaginary);
    for (int index = 0; index < original.length; index++) {
      assertEquals(original[index], samplesReal[index], 1e-9);
      assertEquals(0.0, samplesImaginary[index], 1e-9);
    }
  }

  @Test
  public void testDiscreteCosineTransformOneAndTwoDimensional() {
    final double[] flat = {2, 2, 2, 2};
    final double[] spectrum = DiscreteCosineTransform.forward(flat);
    assertEquals(4.0, spectrum[0], 1e-9);
    for (int index = 1; index < spectrum.length; index++) {
      assertEquals(0.0, spectrum[index], 1e-9);
    }
    final double[] restoredFlat = DiscreteCosineTransform.inverse(spectrum);
    for (int index = 0; index < flat.length; index++) {
      assertEquals(flat[index], restoredFlat[index], 1e-9);
    }

    final double[] signal = new double[16];
    for (int index = 0; index < signal.length; index++) {
      signal[index] = Math.sin(index * 0.3) + 0.1 * index;
    }
    final double[] transformed = DiscreteCosineTransform.forward(signal);
    final double[] reconstructed = DiscreteCosineTransform.inverse(transformed);
    for (int index = 0; index < signal.length; index++) {
      assertEquals(signal[index], reconstructed[index], 1e-9);
    }

    final double[] block = new double[64];
    for (int index = 0; index < block.length; index++) block[index] = index % 17 - 8;
    final double[] coefficients = DiscreteCosineTransform.forward2D(block, 8);
    final double[] restoredBlock = DiscreteCosineTransform.inverse2D(coefficients, 8);
    for (int index = 0; index < block.length; index++) {
      assertEquals(block[index], restoredBlock[index], 1e-9);
    }
  }

  @Test
  public void testScalarQuantizerAndPredictiveFilter() {
    final double[] values = {-1.2, 0.3, 2.7};
    final int[] quantized = ScalarQuantizer.quantize(values, 0.5);
    final double[] dequantized = ScalarQuantizer.dequantize(quantized, 0.5);
    for (int index = 0; index < values.length; index++) {
      assertTrue(Math.abs(values[index] - dequantized[index]) <= 0.25 + 1e-9);
    }
    for (int filter = PredictiveFilter.NONE; filter <= PredictiveFilter.PAETH; filter++) {
      for (int left = 0; left < 256; left += 37) {
        for (int up = 0; up < 256; up += 41) {
          final int upLeft = (left + up) / 2;
          final int encoded = PredictiveFilter.encode(filter, 173, left, up, upLeft);
          assertEquals(173, PredictiveFilter.decode(filter, encoded, left, up, upLeft));
        }
      }
    }
  }
}

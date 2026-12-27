/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.lossy;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.function.Consumer;
import java.util.function.Function;
import org.dcp.entities.lossy.BandingTransformer;
import org.dcp.entities.lossy.BloomFilterQuantizer;
import org.dcp.entities.lossy.ClusteringTransformer;
import org.dcp.entities.lossy.DifferentialTransformer;
import org.dcp.entities.lossy.DimensionalSampler;
import org.dcp.entities.lossy.DynamicRangeTransformer;
import org.dcp.entities.lossy.EigenvalueSampler;
import org.dcp.entities.lossy.ExponentialRangeTransformer;
import org.dcp.entities.lossy.FractalTransformer;
import org.dcp.entities.lossy.HyperLogLog;
import org.dcp.entities.lossy.PeriodicWaveTransformer;
import org.dcp.entities.lossy.PolynomialEquationQuantizer;
import org.dcp.entities.lossy.RegressionTransformer;
import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.lossy.VectorQuantizer;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class LossyEncodingTest {

  private static byte[] encode(final Consumer<BitOutputStream> writer) {
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    writer.accept(out);
    out.flushBits();
    return out.toByteArray();
  }

  private static <T> T decode(final Function<BitInputStream, T> reader, final byte[] encoded) {
    return reader.apply(new ByteArrayBitInputStream(encoded));
  }

  private static <T> T roundTrip(
      final Consumer<BitOutputStream> writer, final Function<BitInputStream, T> reader) {
    return decode(reader, encode(writer));
  }

  private static void assertClose(
      final double expected, final double actual, final double tolerance) {
    assertTrue(
        String.format("Expected %.6f but got %.6f", expected, actual),
        Math.abs(expected - actual) <= tolerance);
  }

  @Test
  public void testDimensionalSampler() {
    final double[][] points = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
    final double[][] sampled = DimensionalSampler.sample(points, new int[] {0, 2});
    assertArrayEquals(new double[] {1, 3}, sampled[0], 0);
    assertArrayEquals(new double[] {4, 6}, sampled[1], 0);
    assertArrayEquals(new double[] {7, 9}, sampled[2], 0);
    final byte[] encoded = encode(out -> DimensionalSampler.writeTo(out, points, new int[] {0, 2}));
    final double[][] decoded = decode(DimensionalSampler::readFrom, encoded);
    assertArrayEquals(sampled[0], decoded[0], 0);
    assertArrayEquals(sampled[2], decoded[2], 0);
    assertArrayEquals(new int[] {0, 2}, decode(DimensionalSampler::readDimensions, encoded));
  }

  @Test
  public void testEigenvalueSampler() {
    final double[][] data = {{0, 0}, {1, 2}, {2, 4}, {3, 6}, {4, 8}};
    final double[][] sampled = EigenvalueSampler.sample(data, 1);
    for (int row = 0; row < data.length; row++) {
      assertClose(data[row][0], sampled[row][0], 1e-5);
      assertClose(data[row][1], sampled[row][1], 1e-5);
    }
    final double[][] decoded =
        roundTrip(out -> EigenvalueSampler.writeTo(out, data, 2), EigenvalueSampler::readFrom);
    for (int row = 0; row < data.length; row++) {
      assertClose(data[row][0], decoded[row][0], 1e-5);
      assertClose(data[row][1], decoded[row][1], 1e-5);
    }
  }

  @Test
  public void testHyperLogLog() {
    final HyperLogLog sketch = new HyperLogLog(12);
    for (long value = 0; value < 5000; value++) {
      sketch.add(value);
    }
    final double estimate = sketch.estimate();
    assertTrue("Estimate too low: " + estimate, estimate > 4000 && estimate < 6000);
    final HyperLogLog decoded = roundTrip(sketch::writeTo, HyperLogLog::readFrom);
    assertEquals(estimate, decoded.estimate(), 0.5);
  }

  @Test
  public void testDynamicRangeTransformer() {
    final double[] values = {-10, -1, 0, 5, 10};
    final double[] decoded =
        roundTrip(
            out -> DynamicRangeTransformer.writeTo(out, values, 8),
            DynamicRangeTransformer::readFrom);
    assertEquals(values.length, decoded.length);
    for (int index = 0; index < values.length; index++) {
      assertClose(values[index], decoded[index], 20.0 / 255 + 0.01);
    }
    final double[] empty =
        roundTrip(
            out -> DynamicRangeTransformer.writeTo(out, new double[0], 8),
            DynamicRangeTransformer::readFrom);
    assertEquals(0, empty.length);
  }

  @Test
  public void testDifferentialTransformer() {
    final double[] values = {1.5, 2.0, 10.0, 9.5, 100.0};
    final double[] deltas = DifferentialTransformer.transform(values);
    assertClose(1.5, deltas[0], 0);
    assertClose(0.5, deltas[1], 0);
    assertClose(-0.5, deltas[3], 0);
    final double[] inverse = DifferentialTransformer.inverse(deltas);
    for (int index = 0; index < values.length; index++) {
      assertClose(values[index], inverse[index], 0);
    }
    final double[] decoded =
        roundTrip(
            out -> DifferentialTransformer.writeTo(out, values), DifferentialTransformer::readFrom);
    for (int index = 0; index < values.length; index++) {
      assertClose(values[index], decoded[index], 0);
    }
  }

  @Test
  public void testExponentialRangeTransformer() {
    final double[] values = {0.001, 0.01, 0.1, 1.0, 10.0, 100.0, 1000.0};
    final double[] decoded =
        roundTrip(
            out -> ExponentialRangeTransformer.writeTo(out, values, 12),
            ExponentialRangeTransformer::readFrom);
    for (int index = 0; index < values.length; index++) {
      final double relativeError = Math.abs(decoded[index] - values[index]) / values[index];
      assertTrue("Relative error too large: " + relativeError, relativeError < 0.02);
    }
    try {
      encode(out -> ExponentialRangeTransformer.writeTo(out, new double[] {0.0}, 8));
      fail("Should reject non-positive value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testClusteringTransformer() {
    final double[] values = {0, 0.5, 1.0, 100, 100.5, 101};
    final double[] decoded =
        roundTrip(
            out -> ClusteringTransformer.writeTo(out, values, 2, 10),
            ClusteringTransformer::readFrom);
    assertEquals(values.length, decoded.length);
    for (int index = 0; index < 3; index++) {
      assertClose(0.5, decoded[index], 1.0);
    }
    for (int index = 3; index < 6; index++) {
      assertClose(100.5, decoded[index], 1.0);
    }
  }

  @Test
  public void testBandingAndScalarQuantizers() {
    final double[] banded =
        roundTrip(
            out -> BandingTransformer.writeTo(out, new double[] {0.1, 1.2, 2.4}, 1.0),
            BandingTransformer::readFrom);
    for (int index = 0; index < 3; index++) {
      assertTrue(Math.abs(banded[index] - new double[] {0.1, 1.2, 2.4}[index]) <= 0.5);
    }
    final double[] scaled =
        roundTrip(
            out -> ScalarQuantizer.writeTo(out, new double[] {-1.2, 0.3, 2.7}, 0.5),
            ScalarQuantizer::readFrom);
    for (int index = 0; index < 3; index++) {
      assertTrue(Math.abs(scaled[index] - new double[] {-1.2, 0.3, 2.7}[index]) <= 0.25 + 1e-9);
    }
    try {
      encode(out -> ScalarQuantizer.writeTo(out, new double[] {1.0}, 0.0));
      fail("Should reject zero step size");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testVectorQuantizer() {
    final double[][] vectors = {{0, 0}, {1, 0}, {10, 10}, {11, 10}};
    final double[][] decoded =
        roundTrip(out -> VectorQuantizer.writeTo(out, vectors, 2, 10), VectorQuantizer::readFrom);
    assertEquals(4, decoded.length);
    for (int row = 0; row < vectors.length; row++) {
      final double dx = decoded[row][0] - vectors[row][0];
      final double dy = decoded[row][1] - vectors[row][1];
      assertTrue(Math.sqrt(dx * dx + dy * dy) < 2.0);
    }
    final double[][] empty =
        roundTrip(
            out -> VectorQuantizer.writeTo(out, new double[0][], 2, 1), VectorQuantizer::readFrom);
    assertEquals(0, empty.length);
  }

  @Test
  public void testFractalAndPeriodicTransformers() {
    final double[] linear = new double[11];
    for (int index = 0; index < linear.length; index++) linear[index] = index * 2.0;
    final double[] fractal =
        roundTrip(out -> FractalTransformer.writeTo(out, linear, 2), FractalTransformer::readFrom);
    assertArrayEquals(linear, fractal, 1e-9);

    final double[] pattern = {1, 2, 3};
    final double[] periodic = new double[12];
    for (int index = 0; index < periodic.length; index++) periodic[index] = pattern[index % 3];
    final double[] reconstructed =
        roundTrip(
            out -> PeriodicWaveTransformer.writeTo(out, periodic, 3),
            PeriodicWaveTransformer::readFrom);
    assertArrayEquals(periodic, reconstructed, 1e-9);
  }

  @Test
  public void testPolynomialAndRegressionTransformers() {
    final double[] linear = new double[20];
    final double[] quadratic = new double[20];
    for (int index = 0; index < 20; index++) {
      linear[index] = 3.0 + 2.0 * index;
      quadratic[index] = 1.0 + 2.0 * index + 0.5 * index * index;
    }
    final double[] linearDecoded =
        roundTrip(
            out -> PolynomialEquationQuantizer.writeTo(out, linear, 1),
            PolynomialEquationQuantizer::readFrom);
    for (int index = 0; index < 20; index++) {
      assertClose(linear[index], linearDecoded[index], 1e-6);
    }
    final double[] quadraticDecoded =
        roundTrip(
            out -> PolynomialEquationQuantizer.writeTo(out, quadratic, 2),
            PolynomialEquationQuantizer::readFrom);
    for (int index = 0; index < 20; index++) {
      assertClose(quadratic[index], quadraticDecoded[index], 1e-5);
    }
    final double[] regressionDecoded =
        roundTrip(
            out -> RegressionTransformer.writeTo(out, linear), RegressionTransformer::readFrom);
    for (int index = 0; index < 20; index++) {
      assertClose(linear[index], regressionDecoded[index], 1e-6);
    }
  }

  @Test
  public void testBloomFilterQuantizer() {
    final BloomFilterQuantizer filter = new BloomFilterQuantizer(2048, 5);
    for (long value = 0; value < 100; value++) {
      filter.add(value);
    }
    for (long value = 0; value < 100; value++) {
      assertTrue(filter.mightContain(value));
    }
    int falsePositives = 0;
    for (long value = 1000; value < 2000; value++) {
      if (filter.mightContain(value)) falsePositives++;
    }
    assertTrue("Too many false positives: " + falsePositives, falsePositives < 50);
    final BloomFilterQuantizer decoded = roundTrip(filter::writeTo, BloomFilterQuantizer::readFrom);
    for (long value = 0; value < 100; value++) {
      assertTrue(decoded.mightContain(value));
    }
    assertFalse(decoded.bits().length == 0);
  }
}

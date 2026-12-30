/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.lossy;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.bit.ProgressiveHint;
import org.dcp.entities.lossy.KvCacheDeltaCodec;
import org.dcp.entities.lossy.MatryoshkaVectorQuantizer;
import org.dcp.entities.lossy.TopKSparseDeltaCodec;
import org.dcp.entities.specialized.SymplecticIntegrator;
import org.junit.Test;

public class LossyResidualAndSymplecticTest {

  @Test
  public void testKvCacheDeltaAndOutliers() {
    final float[] values = {
      1.0f, 2.0f,
      1.1f, 2.1f,
      50.0f, 2.2f,
      1.2f, 2.3f
    };
    final KvCacheDeltaCodec.Hint hint = new KvCacheDeltaCodec.Hint(2, 1);
    final KvCacheDeltaCodec.Result result = KvCacheDeltaCodec.encode(values, hint);
    assertEquals(4, result.sequenceLength());
    assertEquals(2, result.channels());
    assertEquals(hint.outlierLimit(), result.outlierLimit());
    final float[] restored = KvCacheDeltaCodec.decode(result);
    assertEquals(50.0f, restored[4], 0.0f);
    assertEquals(1.0f, restored[0], 0.0f);
    assertEquals(1.1f, restored[2], 0.5f);
    assertEquals(2.3f, restored[7], 0.5f);
    final KvCacheDeltaCodec.Result empty =
        KvCacheDeltaCodec.encode(new float[0], new KvCacheDeltaCodec.Hint(2, 1));
    assertEquals(0, empty.sequenceLength());
    assertEquals(0, KvCacheDeltaCodec.decode(empty).length);
    final float[] codes = result.channelScales();
    codes[0] = 99.0f;
    assertTrue(result.channelScales()[0] != 99.0f);
    expectIllegal(() -> KvCacheDeltaCodec.encode(null, hint));
    expectIllegal(() -> KvCacheDeltaCodec.encode(values, null));
    expectIllegal(() -> KvCacheDeltaCodec.encode(new float[3], hint));
    expectIllegal(() -> new KvCacheDeltaCodec.Hint(0, 0));
    expectIllegal(() -> new KvCacheDeltaCodec.Hint(2, -1));
    expectIllegal(() -> KvCacheDeltaCodec.decode(null));
  }

  @Test
  public void testMatryoshkaOrderedPrefixesAndProgressiveLayers() {
    final float[] vector = new float[256];
    for (int index = 0; index < vector.length; index++) {
      vector[index] = (float) Math.sin(index * 0.11) * 10.0f;
    }
    final int[] dimensions = {64, 128, 256};
    final float[][] all =
        MatryoshkaVectorQuantizer.quantize(vector, dimensions, new ProgressiveHint(256));
    assertEquals(3, all.length);
    assertEquals(64, all[0].length);
    assertEquals(128, all[1].length);
    assertEquals(256, all[2].length);
    final float[][] firstTwo =
        MatryoshkaVectorQuantizer.quantize(vector, dimensions, new ProgressiveHint(256, 100L, 1));
    assertEquals(2, firstTwo.length);
    assertEquals(128, firstTwo[1].length);
    final float[][] firstOnly =
        MatryoshkaVectorQuantizer.quantize(vector, dimensions, new ProgressiveHint(256, null, 0));
    assertEquals(1, firstOnly.length);
    assertEquals(64, firstOnly[0].length);
    final float[][] none =
        MatryoshkaVectorQuantizer.quantize(vector, dimensions, new ProgressiveHint(0, 0L, 0));
    assertEquals(1, none.length);
    expectIllegal(
        () -> MatryoshkaVectorQuantizer.quantize(null, dimensions, new ProgressiveHint(1)));
    expectIllegal(() -> MatryoshkaVectorQuantizer.quantize(vector, null, new ProgressiveHint(1)));
    expectIllegal(
        () -> MatryoshkaVectorQuantizer.quantize(vector, new int[0], new ProgressiveHint(1)));
    expectIllegal(
        () ->
            MatryoshkaVectorQuantizer.quantize(vector, new int[] {64, 64}, new ProgressiveHint(1)));
    expectIllegal(
        () -> MatryoshkaVectorQuantizer.quantize(vector, new int[] {300}, new ProgressiveHint(1)));
    expectIllegal(() -> MatryoshkaVectorQuantizer.quantize(vector, dimensions, null));
  }

  @Test
  public void testTopKSparseDeltaAndFeedbackResidual() {
    final float[] gradient = {0.1f, -7.0f, 0.2f, 3.0f, -0.05f};
    final TopKSparseDeltaCodec.Result result = TopKSparseDeltaCodec.encode(gradient, 2);
    assertEquals(gradient.length, result.length());
    assertEquals(2, result.indices().length);
    assertEquals(2, result.values().length);
    final float[] dense = TopKSparseDeltaCodec.decode(result);
    final float[] residual = result.residual();
    assertEquals(-7.0f, dense[1], 0.0f);
    assertEquals(3.0f, dense[3], 0.0f);
    for (int index = 0; index < gradient.length; index++) {
      assertEquals("Feedback residual", gradient[index], dense[index] + residual[index], 1.0e-6f);
    }
    final TopKSparseDeltaCodec.Result zeros = TopKSparseDeltaCodec.encode(new float[3], 2);
    assertEquals(0.0f, TopKSparseDeltaCodec.decode(zeros)[0], 0.0f);
    assertEquals(0.0f, TopKSparseDeltaCodec.encode(new float[3], 0).residual()[0], 0.0f);
    expectIllegal(() -> TopKSparseDeltaCodec.encode(null, 1));
    expectIllegal(() -> TopKSparseDeltaCodec.encode(gradient, -1));
    expectIllegal(() -> TopKSparseDeltaCodec.encode(gradient, gradient.length + 1));
    expectIllegal(() -> TopKSparseDeltaCodec.decode(null));
  }

  @Test
  public void testSymplecticEnergyAndMomentumBounds() {
    final SymplecticIntegrator.Acceleration harmonic =
        new SymplecticIntegrator.Acceleration() {
          @Override
          public double accelerate(final int step, final int dimension, final double[] positions) {
            return -positions[dimension];
          }
        };
    final SymplecticIntegrator.Result orbit =
        SymplecticIntegrator.simulate(
            new double[] {1.0, 0.0}, new double[] {0.0, 1.0}, 2000, 0.01, harmonic);
    final double initialEnergy = orbit.initialEnergy();
    final double finalEnergy = orbit.finalEnergy();
    assertTrue(initialEnergy > 0.0);
    assertTrue(
        "Symplectic energy drift too high: " + Math.abs(finalEnergy - initialEnergy),
        Math.abs(finalEnergy - initialEnergy) / initialEnergy < 0.05);
    final SymplecticIntegrator.Acceleration free =
        new SymplecticIntegrator.Acceleration() {
          @Override
          public double accelerate(final int step, final int dimension, final double[] positions) {
            return 0.0;
          }
        };
    final SymplecticIntegrator.Result inertial =
        SymplecticIntegrator.simulate(
            new double[] {0.0, 0.0}, new double[] {1.0, 2.0}, 100, 0.1, free);
    assertEquals(inertial.initialMomentum(), inertial.finalMomentum(), 1.0e-12);
    expectIllegal(() -> SymplecticIntegrator.simulate(null, new double[0], 1, 0.1, free));
    expectIllegal(() -> SymplecticIntegrator.simulate(new double[1], null, 1, 0.1, free));
    expectIllegal(() -> SymplecticIntegrator.simulate(new double[1], new double[2], 1, 0.1, free));
    expectIllegal(() -> SymplecticIntegrator.simulate(new double[1], new double[1], -1, 0.1, free));
    expectIllegal(() -> SymplecticIntegrator.simulate(new double[1], new double[1], 1, 0.0, free));
    expectIllegal(() -> SymplecticIntegrator.simulate(new double[1], new double[1], 1, 0.1, null));
  }
}

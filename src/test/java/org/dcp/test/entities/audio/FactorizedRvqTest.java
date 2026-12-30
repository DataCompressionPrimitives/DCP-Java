/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.audio;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;

import org.dcp.entities.audio.FactorizedRvq;
import org.junit.Test;

public class FactorizedRvqTest {

  @Test
  public void testFactorizedRvq() {
    final float[][][] codebooks = {
      {{1, 0}, {0, 1}},
      {{0.5f, 0.5f}, {-0.5f, 0.5f}}
    };
    final FactorizedRvq.Result result =
        FactorizedRvq.quantize(new float[] {1.25f, 0.75f}, codebooks);
    assertArrayEquals(new int[] {0, 0}, result.indices());
    assertArrayEquals(new float[] {1.5f, 0.5f}, result.reconstruction(), 1.0e-6f);
    assertArrayEquals(
        result.reconstruction(), FactorizedRvq.reconstruct(result.indices(), codebooks), 1.0e-6f);
    final FactorizedRvq.Result exact = FactorizedRvq.quantize(new float[] {1.0f, 0.0f}, codebooks);
    assertArrayEquals(new int[] {0, FactorizedRvq.SKIP}, exact.indices());
    assertArrayEquals(new float[] {1.0f, 0.0f}, exact.reconstruction(), 1.0e-6f);
    assertArrayEquals(
        exact.reconstruction(), FactorizedRvq.reconstruct(exact.indices(), codebooks), 1.0e-6f);
    assertArrayEquals(
        new float[] {0.6f, 0.8f}, FactorizedRvq.normalize(new float[] {3, 4}), 1.0e-6f);
    expectIllegal(() -> FactorizedRvq.normalize(null));
    expectIllegal(() -> FactorizedRvq.normalize(new float[] {0, 0}));
    expectIllegal(() -> FactorizedRvq.normalize(new float[] {Float.NaN}));
    expectIllegal(() -> FactorizedRvq.quantize(null, codebooks));
    expectIllegal(() -> FactorizedRvq.quantize(new float[0], codebooks));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], null));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], new float[0][][]));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], new float[][][] {null}));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], new float[][][] {new float[0][]}));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], new float[][][] {{{1}}}));
    expectIllegal(() -> FactorizedRvq.quantize(new float[2], new float[][][] {{{Float.NaN, 0}}}));
    expectIllegal(() -> FactorizedRvq.reconstruct(null, codebooks));
    expectIllegal(() -> FactorizedRvq.reconstruct(new int[] {1}, codebooks));
    expectIllegal(() -> FactorizedRvq.reconstruct(new int[] {2, 0}, codebooks));
    expectIllegal(() -> FactorizedRvq.reconstruct(new int[] {0, 0}, new float[][][] {null, null}));
  }
}

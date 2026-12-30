/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.lossy;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.dcp.entities.lossy.TensorTrainPacking;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class TensorTrainPackingTest {

  @Test
  public void testContractAndRoundTrip() {
    final TensorTrainPacking.Core first =
        new TensorTrainPacking.Core(1, 2, 2, new double[] {1, 2, 3, 4});
    final TensorTrainPacking.Core second =
        new TensorTrainPacking.Core(2, 2, 1, new double[] {5, 6, 7, 8});
    final List<TensorTrainPacking.Core> cores = Arrays.asList(first, second);
    assertEquals(1, first.leftRank());
    assertEquals(2, first.physicalSize());
    assertEquals(2, first.rightRank());
    assertEquals(4.0, first.value(0, 1, 1), 0.0);
    assertArrayEquals(new double[] {19, 22, 43, 50}, TensorTrainPacking.contract(cores), 0.0);
    assertEquals(19.0, TensorTrainPacking.contractAt(cores, 0, 0), 0.0);
    assertEquals(22.0, TensorTrainPacking.contractAt(cores, 0, 1), 0.0);
    assertEquals(43.0, TensorTrainPacking.contractAt(cores, 1, 0), 0.0);
    assertEquals(50.0, TensorTrainPacking.contractAt(cores, 1, 1), 0.0);
    final byte[] encoded;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      TensorTrainPacking.pack(output, cores);
      encoded = output.toByteArray();
    }
    final List<TensorTrainPacking.Core> restored =
        TensorTrainPacking.unpack(new ByteArrayBitInputStream(encoded));
    assertEquals(2, restored.size());
    assertArrayEquals(new double[] {19, 22, 43, 50}, TensorTrainPacking.contract(restored), 0.0);
    assertArrayEquals(new double[0], TensorTrainPacking.contract(Collections.emptyList()), 0.0);
    final double[] firstValues = first.values();
    firstValues[0] = 99;
    assertEquals(1.0, first.values()[0], 0.0);
  }

  @Test
  public void testThreeCoreContractionReusesStateBuffers() {
    final TensorTrainPacking.Core first =
        new TensorTrainPacking.Core(1, 2, 2, new double[] {1, 2, 3, 4});
    final TensorTrainPacking.Core middle =
        new TensorTrainPacking.Core(2, 2, 2, new double[] {1, 0, 2, 0, 0, 3, 0, 4});
    final TensorTrainPacking.Core last =
        new TensorTrainPacking.Core(2, 2, 1, new double[] {1, 2, 3, 4});
    final List<TensorTrainPacking.Core> cores = Arrays.asList(first, middle, last);
    final double[] dense = TensorTrainPacking.contract(cores);
    assertArrayEquals(new double[] {19, 26, 26, 36, 39, 54, 54, 76}, dense, 0.0);
    for (int x = 0; x < 2; x++) {
      for (int y = 0; y < 2; y++) {
        for (int z = 0; z < 2; z++) {
          assertEquals(
              dense[x * 4 + y * 2 + z], TensorTrainPacking.contractAt(cores, x, y, z), 0.0);
        }
      }
    }
  }

  @Test
  public void testValidationAndMalformedRankChains() {
    final TensorTrainPacking.Core first =
        new TensorTrainPacking.Core(1, 2, 2, new double[] {1, 2, 3, 4});
    final TensorTrainPacking.Core second =
        new TensorTrainPacking.Core(2, 2, 1, new double[] {5, 6, 7, 8});
    final TensorTrainPacking.Core mismatch =
        new TensorTrainPacking.Core(1, 2, 1, new double[] {1, 2});
    expectIllegalOrBounds(() -> new TensorTrainPacking.Core(0, 2, 1, new double[0]));
    expectIllegalOrBounds(() -> new TensorTrainPacking.Core(1, 0, 1, new double[0]));
    expectIllegalOrBounds(() -> new TensorTrainPacking.Core(1, 1, 0, new double[0]));
    expectIllegalOrBounds(() -> new TensorTrainPacking.Core(1, 2, 1, null));
    expectIllegalOrBounds(() -> new TensorTrainPacking.Core(1, 2, 1, new double[1]));
    expectIllegalOrBounds(() -> first.value(-1, 0, 0));
    expectIllegalOrBounds(() -> first.value(0, 2, 0));
    expectIllegalOrBounds(() -> first.value(0, 0, 2));
    expectIllegalOrBounds(() -> TensorTrainPacking.pack(null, Arrays.asList(first)));
    expectIllegalOrBounds(() -> TensorTrainPacking.pack(new ByteArrayBitOutputStream(), null));
    expectIllegalOrBounds(
        () -> TensorTrainPacking.pack(new ByteArrayBitOutputStream(), Arrays.asList(first, null)));
    expectIllegalOrBounds(() -> TensorTrainPacking.unpack(null));
    expectIllegalOrBounds(() -> TensorTrainPacking.contract(null));
    expectIllegalOrBounds(() -> TensorTrainPacking.contract(Collections.singletonList(first)));
    expectIllegalOrBounds(() -> TensorTrainPacking.contract(Arrays.asList(first, mismatch)));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(null, 0, 0));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(Arrays.asList(first, second), null));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(Collections.emptyList(), 0));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(Arrays.asList(first, second), 0));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(Arrays.asList(first, second), -1, 0));
    expectIllegalOrBounds(() -> TensorTrainPacking.contractAt(Arrays.asList(first, second), 0, 2));
  }
}

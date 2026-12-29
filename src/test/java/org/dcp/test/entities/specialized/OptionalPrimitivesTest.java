/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.specialized;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.Random;
import org.dcp.entities.signal.HadamardTransform;
import org.dcp.entities.specialized.ContentDefinedChunker;
import org.dcp.entities.specialized.IntraPredictor;
import org.dcp.entities.specialized.LoopFilter;
import org.dcp.entities.specialized.PerceptualWeights;
import org.dcp.entities.specialized.Quadtree;
import org.dcp.entities.specialized.RollingHash;
import org.junit.Test;

public class OptionalPrimitivesTest {

  @Test
  public void testHadamardRoundTrip() {
    final double[] input = {1.0, -2.0, 0.5, 3.0, 0.25, -1.5, 2.0, 0.0};
    final double[] transformed = HadamardTransform.forward(input);
    final double[] restored = HadamardTransform.inverse(transformed);
    for (int index = 0; index < input.length; index++) {
      assertEquals(input[index], restored[index], 1e-9);
    }
    try {
      HadamardTransform.forward(new double[3]);
      fail("Should reject non-power-of-two Hadamard length");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testRollingHashAndContentDefinedChunking() {
    final byte[] data = new byte[5000];
    new Random(11).nextBytes(data);
    final RollingHash hash = new RollingHash(4, 257L);
    for (int index = 0; index < 4; index++) hash.append(data[index]);
    final long initial = hash.value();
    final RollingHash reference = new RollingHash(4, 257L);
    for (int index = 1; index < 4; index++) reference.append(data[index]);
    reference.append(data[4]);
    hash.slide(data[0], data[4]);
    assertEquals(reference.value(), hash.value());

    final List<ContentDefinedChunker.Chunk> chunks =
        ContentDefinedChunker.chunk(data, 64, 512, 128, 257L);
    assertTrue(chunks.size() > 5);
    int position = 0;
    for (final ContentDefinedChunker.Chunk chunk : chunks) {
      assertEquals(position, chunk.offset);
      assertTrue(chunk.length >= 64 && chunk.length <= 512);
      position += chunk.length;
    }
    assertEquals(data.length, position);
    final List<ContentDefinedChunker.Chunk> duplicate =
        ContentDefinedChunker.chunk(data, 64, 512, 128, 257L);
    assertEquals(chunks.size(), duplicate.size());
    for (int index = 0; index < chunks.size(); index++) {
      assertEquals(chunks.get(index).offset, duplicate.get(index).offset);
      assertEquals(chunks.get(index).length, duplicate.get(index).length);
    }
  }

  @Test
  public void testPerceptualWeightsAndMaskingThreshold() {
    final PerceptualWeights weights = PerceptualWeights.linear(4, 1.0, 4.0);
    assertEquals(1.0, weights.weight(0), 1e-9);
    assertEquals(4.0, weights.weight(3), 1e-9);
    final double[] coefficients = {10.0, 5.0, -2.0, 1.0};
    final double[] weighted = weights.apply(coefficients);
    final double[] restored = weights.inverse(weighted);
    for (int index = 0; index < coefficients.length; index++) {
      assertEquals(coefficients[index], restored[index], 1e-9);
    }
    assertTrue(weights.maskingThreshold(3, 8.0) < weights.maskingThreshold(0, 8.0));
    try {
      new PerceptualWeights(new double[] {1.0, 0.0});
      fail("Should reject non-positive perceptual weight");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testQuadtreeIntraPredictionAndLoopFilter() {
    final int[][] frames = new int[8][8];
    for (int y = 0; y < 8; y++) {
      for (int x = 0; x < 8; x++) frames[y][x] = x * 20 + y * 5;
    }
    final int[] frame = new int[64];
    for (int y = 0; y < 8; y++) System.arraycopy(frames[y], 0, frame, y * 8, 8);
    final int[] prediction =
        IntraPredictor.predict(frame, 8, 8, 4, 4, 4, IntraPredictor.PLANAR, 128);
    assertEquals(16, prediction.length);
    assertEquals(87, prediction[0]);
    final int[] filtered = frame.clone();
    LoopFilter.deblock(filtered, 8, 8, 4, 100);
    assertTrue(filtered[0] != frame[0] || filtered[4] != frame[4]);
    java.util.List<Quadtree.Block> blocks = Quadtree.partition(16, 16, 4, 16, block -> true);
    assertEquals(16, blocks.size());
    assertEquals(4, blocks.get(0).size);
    blocks = Quadtree.partition(16, 16, 4, 16, block -> false);
    assertEquals(1, blocks.size());
    assertEquals(16, blocks.get(0).size);
  }
}

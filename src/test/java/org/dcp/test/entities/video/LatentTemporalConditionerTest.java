/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.video;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.dcp.entities.video.LatentTemporalConditioner;
import org.junit.Test;

public class LatentTemporalConditionerTest {

  @Test
  public void testTemporalConditioningAndRefresh() {
    final short[] frames = new short[32];
    for (int frame = 0; frame < 16; frame++) {
      frames[frame * 2] = (short) (frame * 100);
      frames[frame * 2 + 1] = (short) (frame * -50);
    }
    final int[] latent = LatentTemporalConditioner.downsample8(frames, 2);
    assertEquals(4, latent.length);
    assertEquals(350, latent[0]);
    assertEquals(-175, latent[1]);
    final short[] expanded = LatentTemporalConditioner.upsample8(latent, 16, 2);
    assertEquals(frames.length, expanded.length);
    for (int frame = 0; frame < 16; frame++) {
      assertEquals(latent[(frame / 8) * 2], expanded[frame * 2]);
    }
    final short[] inter = {1, 1, 2, 2, 3, 3};
    final short[] intra = {9, 9, 8, 8, 7, 7};
    assertArrayEquals(
        new short[] {9, 9, 2, 2, 7, 7},
        LatentTemporalConditioner.blendRefresh(inter, intra, 2, new boolean[] {true, false, true}));
    expectIllegal(() -> LatentTemporalConditioner.downsample8(null, 2));
    expectIllegal(() -> LatentTemporalConditioner.downsample8(new short[3], 2));
    expectIllegal(() -> LatentTemporalConditioner.upsample8(null, 8, 2));
    expectIllegal(() -> LatentTemporalConditioner.upsample8(new int[2], 8, 0));
    expectIllegal(() -> LatentTemporalConditioner.upsample8(new int[0], 8, 2));
    expectIllegal(() -> LatentTemporalConditioner.blendRefresh(null, intra, 2, new boolean[3]));
    expectIllegal(
        () -> LatentTemporalConditioner.blendRefresh(inter, new short[2], 2, new boolean[3]));
    expectIllegal(() -> LatentTemporalConditioner.blendRefresh(inter, intra, 2, new boolean[2]));
  }
}

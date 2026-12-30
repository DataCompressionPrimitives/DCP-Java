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
import static org.junit.Assert.assertTrue;

import org.dcp.entities.video.FilmGrainSideChannel;
import org.junit.Test;

public class FilmGrainSideChannelTest {

  @Test
  public void testFilmGrainSideChannel() {
    final FilmGrainSideChannel grain = new FilmGrainSideChannel(100, 64, 42L);
    assertEquals(100, grain.intensity());
    assertEquals(64, grain.correlation());
    assertEquals(42L, grain.seed());
    final int[] first = grain.generate(16);
    assertArrayEquals(first, grain.generate(16));
    for (final int sample : first) assertTrue(sample >= 0 && sample <= 255);
    final int[] silent = new FilmGrainSideChannel(0, 64, 1L).generate(4);
    for (final int sample : silent) assertEquals(128, sample);
    assertEquals(0, grain.generate(0).length);
    expectIllegal(() -> new FilmGrainSideChannel(-1, 0, 0));
    expectIllegal(() -> new FilmGrainSideChannel(256, 0, 0));
    expectIllegal(() -> new FilmGrainSideChannel(0, -1, 0));
    expectIllegal(() -> new FilmGrainSideChannel(0, 256, 0));
    expectIllegal(() -> grain.generate(-1));
  }
}

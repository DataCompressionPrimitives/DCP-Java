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
import static org.junit.Assert.assertEquals;

import org.dcp.entities.audio.FactorizedRvq;
import org.dcp.entities.audio.SemanticAudioRvq;
import org.dcp.entities.bit.ProgressiveHint;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class SemanticAudioRvqTest {

  @Test
  public void testSemanticFirstMultiScaleRvqFraming() {
    final float[][] semantic = {{1.0f, 0.0f}, {0.0f, 1.0f}};
    final float[][][][] scales = {
      {{{0.5f, 0.5f}}},
      {{{0.25f, 0.25f}}}
    };
    final float[] vector = {1.75f, 0.75f};
    final SemanticAudioRvq.Frame frame = SemanticAudioRvq.quantizeFrame(vector, semantic, scales);
    assertEquals(2, frame.dimension());
    assertEquals(0, frame.semanticIndex());
    assertArrayEquals(new int[] {0}, frame.scaleIndices()[0]);
    assertArrayEquals(new int[] {0}, frame.scaleIndices()[1]);
    final float[][] prefixes = SemanticAudioRvq.progressiveReconstruction(frame, semantic, scales);
    assertArrayEquals(new float[] {1.0f, 0.0f}, prefixes[0], 1.0e-6f);
    assertArrayEquals(new float[] {1.5f, 0.5f}, prefixes[1], 1.0e-6f);
    assertArrayEquals(new float[] {1.75f, 0.75f}, prefixes[2], 1.0e-6f);
    assertArrayEquals(vector, SemanticAudioRvq.reconstruct(frame, semantic, scales), 1.0e-6f);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, frame);
      final SemanticAudioRvq.Frame decoded =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(output.toByteArray()));
      assertEquals(frame.dimension(), decoded.dimension());
      assertEquals(frame.semanticIndex(), decoded.semanticIndex());
      assertArrayEquals(frame.scaleIndices()[0], decoded.scaleIndices()[0]);
      assertArrayEquals(frame.scaleIndices()[1], decoded.scaleIndices()[1]);
      assertArrayEquals(vector, SemanticAudioRvq.reconstruct(decoded, semantic, scales), 1.0e-6f);
    }
    final SemanticAudioRvq.Frame exact =
        SemanticAudioRvq.quantizeFrame(new float[] {1.0f, 0.0f}, semantic, scales);
    assertArrayEquals(new int[] {FactorizedRvq.SKIP}, exact.scaleIndices()[0]);
    assertArrayEquals(new int[] {FactorizedRvq.SKIP}, exact.scaleIndices()[1]);
    assertArrayEquals(
        new float[] {1.0f, 0.0f}, SemanticAudioRvq.reconstruct(exact, semantic, scales), 1.0e-6f);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, exact);
      final SemanticAudioRvq.Frame decoded =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(output.toByteArray()));
      assertEquals(FactorizedRvq.SKIP, decoded.scaleIndices()[0][0]);
      assertEquals(FactorizedRvq.SKIP, decoded.scaleIndices()[1][0]);
    }
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(null, semantic, scales));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(new float[0], semantic, scales));
    expectIllegal(
        () -> SemanticAudioRvq.quantizeFrame(new float[] {Float.NaN, 0}, semantic, scales));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(vector, null, scales));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(vector, new float[0][], scales));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(vector, new float[][] {{1, 0, 0}}, scales));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(vector, semantic, null));
    expectIllegal(() -> SemanticAudioRvq.quantizeFrame(vector, semantic, new float[][][][] {null}));
    expectIllegal(
        () ->
            SemanticAudioRvq.quantizeFrame(vector, semantic, new float[][][][] {new float[0][][]}));
    expectIllegal(
        () ->
            SemanticAudioRvq.quantizeFrame(
                vector, semantic, new float[][][][] {new float[][][] {null}}));
    expectIllegal(() -> SemanticAudioRvq.reconstruct(null, semantic, scales));
    expectIllegal(
        () ->
            SemanticAudioRvq.reconstruct(
                new SemanticAudioRvq.Frame(2, 2, new int[][] {{0}, {0}}), semantic, scales));
    assertArrayEquals(
        new float[] {1.5f, 0.5f},
        SemanticAudioRvq.reconstruct(
            new SemanticAudioRvq.Frame(2, 0, new int[][] {{0}}), semantic, scales),
        0.0f);
    expectIllegal(
        () ->
            SemanticAudioRvq.reconstruct(
                new SemanticAudioRvq.Frame(2, 0, new int[][] {{0}, {0}, {0}}), semantic, scales));
    expectIllegal(() -> SemanticAudioRvq.writeFrame(null, frame));
    expectIllegal(() -> SemanticAudioRvq.writeFrame(new ByteArrayBitOutputStream(), null));
    expectIllegal(() -> SemanticAudioRvq.readFrame(null));
    expectIllegal(() -> new SemanticAudioRvq.Frame(0, 0, new int[0][]));
    expectIllegal(() -> new SemanticAudioRvq.Frame(2, -1, new int[0][]));
    expectIllegal(() -> new SemanticAudioRvq.Frame(2, 0, null));
    expectIllegal(() -> new SemanticAudioRvq.Frame(2, 0, new int[][] {null}));
    expectIllegal(() -> new SemanticAudioRvq.Frame(2, 0, new int[][] {{65535}}));
  }

  @Test
  public void testProgressiveHintQualityLayersAndPrefixFrames() {
    final float[][] semantic = {{1.0f, 0.0f}, {0.0f, 1.0f}};
    final float[][][][] scales = {
      {{{0.5f, 0.5f}}},
      {{{0.25f, 0.25f}}}
    };
    final float[] vector = {1.75f, 0.75f};
    final SemanticAudioRvq.Frame full = SemanticAudioRvq.quantizeFrame(vector, semantic, scales);
    final float[][] allPrefixes =
        SemanticAudioRvq.progressiveReconstruction(full, semantic, scales);
    final ProgressiveHint semanticOnly = new ProgressiveHint(2, null, 0);
    final float[][] semanticPrefixes =
        SemanticAudioRvq.progressiveReconstruction(full, semantic, scales, semanticOnly);
    assertEquals(1, semanticPrefixes.length);
    assertArrayEquals(allPrefixes[0], semanticPrefixes[0], 0.0f);
    assertArrayEquals(
        allPrefixes[0], SemanticAudioRvq.reconstruct(full, semantic, scales, semanticOnly), 0.0f);
    final ProgressiveHint firstScale = new ProgressiveHint(2, null, 1);
    final float[][] firstScalePrefixes =
        SemanticAudioRvq.progressiveReconstruction(full, semantic, scales, firstScale);
    assertEquals(2, firstScalePrefixes.length);
    assertArrayEquals(allPrefixes[1], firstScalePrefixes[1], 0.0f);
    assertArrayEquals(
        allPrefixes[1], SemanticAudioRvq.reconstruct(full, semantic, scales, firstScale), 0.0f);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, full);
      final byte[] fullBytes = output.toByteArray();
      final SemanticAudioRvq.Frame prefix =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(fullBytes), firstScale);
      assertEquals(1, prefix.scaleIndices().length);
      assertArrayEquals(new int[] {0}, prefix.scaleIndices()[0]);
      assertArrayEquals(
          allPrefixes[1], SemanticAudioRvq.reconstruct(prefix, semantic, scales, firstScale), 0.0f);
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, full, firstScale);
      final SemanticAudioRvq.Frame writtenPrefix =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(output.toByteArray()));
      assertEquals(1, writtenPrefix.scaleIndices().length);
      assertArrayEquals(
          allPrefixes[1], SemanticAudioRvq.reconstruct(writtenPrefix, semantic, scales), 0.0f);
      final SemanticAudioRvq.Frame semanticFrame =
          SemanticAudioRvq.readFrame(
              new ByteArrayBitInputStream(output.toByteArray()), semanticOnly);
      assertEquals(0, semanticFrame.scaleIndices().length);
      assertArrayEquals(
          allPrefixes[0], SemanticAudioRvq.reconstruct(semanticFrame, semantic, scales), 0.0f);
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, full, semanticOnly);
      final SemanticAudioRvq.Frame semanticOnlyFrame =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(output.toByteArray()));
      assertEquals(0, semanticOnlyFrame.scaleIndices().length);
      assertArrayEquals(
          allPrefixes[0], SemanticAudioRvq.reconstruct(semanticOnlyFrame, semantic, scales), 0.0f);
    }
    expectIllegal(() -> SemanticAudioRvq.progressiveReconstruction(full, semantic, scales, null));
    expectIllegal(() -> SemanticAudioRvq.reconstruct(full, semantic, scales, null));
    expectIllegal(() -> SemanticAudioRvq.writeFrame(new ByteArrayBitOutputStream(), full, null));
    expectIllegal(() -> SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(new byte[0]), null));
  }
}

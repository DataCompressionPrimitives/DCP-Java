/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.graphics;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.graphics.GaussianSplatLod;
import org.dcp.entities.graphics.MeshletClusterPage;
import org.dcp.entities.graphics.PoseSpaceDeformation;
import org.dcp.entities.graphics.SplatAttributeAtlas;
import org.dcp.entities.graphics.TextureBlockTranscoder;
import org.dcp.entities.graphics.VirtualTextureMipDelta;
import org.junit.Test;

public class GraphicsPackingAndDeformationTest {

  @Test
  public void testSplatAttributeAtlasWavelet() {
    final GaussianSplatLod.Splat[] splats = {
      new GaussianSplatLod.Splat(
          new float[] {1, 2, 3}, new float[] {0.1f, 0.2f, 0.3f}, 1, 0.5f, new float[] {1, 2, 3}),
      new GaussianSplatLod.Splat(
          new float[] {2, 3, 4}, new float[] {0.4f, 0.5f, 0.6f}, 2, 0.7f, new float[] {4, 5, 6}),
      new GaussianSplatLod.Splat(
          new float[] {3, 4, 5}, new float[] {0.7f, 0.8f, 0.9f}, 3, 0.9f, new float[] {7, 8, 9})
    };
    final SplatAttributeAtlas atlas = SplatAttributeAtlas.fromSplats(splats);
    assertEquals(10, atlas.channels());
    assertEquals(2, atlas.width());
    assertEquals(2, atlas.height());
    final SplatAttributeAtlas forward = atlas.waveletForward();
    final SplatAttributeAtlas inverse = forward.waveletInverse();
    for (int channel = 0; channel < atlas.channels(); channel++) {
      final float[] original = atlas.plane(channel);
      final float[] restored = inverse.plane(channel);
      for (int index = 0; index < original.length; index++) {
        assertEquals(original[index], restored[index], 0.01f);
      }
      final float[] copy = atlas.plane(channel);
      copy[0] = 99.0f;
      assertTrue(atlas.plane(channel)[0] != 99.0f || original[0] == 99.0f);
    }
    assertArrayEquals(new float[] {1, 0, 0, 0}, new float[] {1, 0, 0, 0}, 0.0f);
    expectIllegalOrBounds(() -> SplatAttributeAtlas.fromSplats(null));
    expectIllegalOrBounds(() -> new SplatAttributeAtlas(0, 1, 1, new float[1][0]));
    expectIllegalOrBounds(() -> new SplatAttributeAtlas(1, 1, 0, new float[0][1]));
    expectIllegalOrBounds(() -> new SplatAttributeAtlas(1, 1, 1, null));
    expectIllegalOrBounds(() -> new SplatAttributeAtlas(1, 1, 1, new float[][] {null}));
    expectIllegalOrBounds(() -> new SplatAttributeAtlas(1, 1, 1, new float[][] {{1, 2}}));
    expectIllegalOrBounds(() -> atlas.plane(-1));
    expectIllegalOrBounds(() -> atlas.plane(10));
  }

  @Test
  public void testMeshletPageLocalIndicesAndPositions() {
    final int[] globalIndices = {10, 11, 10, 12};
    final float[] globalPositions = new float[39];
    for (int vertex = 0; vertex < 13; vertex++) {
      globalPositions[vertex * 3] = vertex;
      globalPositions[vertex * 3 + 1] = vertex * 2.0f;
      globalPositions[vertex * 3 + 2] = vertex * -1.0f;
    }
    final MeshletClusterPage page = MeshletClusterPage.build(3, 4, globalIndices, globalPositions);
    assertEquals(3, page.pageId());
    assertEquals(3, page.vertexCount());
    assertEquals(4, page.localIndices().length);
    assertArrayEquals(page.localIndices(), page.localIndices());
    final float[] position = page.position(1);
    assertArrayEquals(new float[] {11, 22, -11}, position, 0.0f);
    expectIllegalOrBounds(() -> MeshletClusterPage.build(-1, 4, globalIndices, globalPositions));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 0, globalIndices, globalPositions));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 4, null, globalPositions));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 4, globalIndices, null));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 4, globalIndices, new float[2]));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 4, new int[] {-1}, globalPositions));
    expectIllegalOrBounds(() -> MeshletClusterPage.build(0, 1, new int[] {0, 1}, globalPositions));
    expectIllegalOrBounds(() -> page.position(-1));
    expectIllegalOrBounds(() -> page.position(3));
  }

  @Test
  public void testTextureBlockTranscoder() {
    final int[] selectors = new int[16];
    for (int index = 0; index < selectors.length; index++) selectors[index] = index % 4;
    final TextureBlockTranscoder block = new TextureBlockTranscoder(0xF800, 0x07E0, selectors);
    for (final TextureBlockTranscoder.Format format : TextureBlockTranscoder.Format.values()) {
      final byte[] payload = block.transcode(format);
      assertEquals(9, payload.length);
      final TextureBlockTranscoder restored = TextureBlockTranscoder.fromTranscoded(payload);
      assertEquals(block.endpoint0(), restored.endpoint0());
      assertEquals(block.endpoint1(), restored.endpoint1());
      assertArrayEquals(selectors, restored.selectors());
    }
    expectIllegalOrBounds(() -> new TextureBlockTranscoder(0x10000, 0, selectors));
    expectIllegalOrBounds(() -> new TextureBlockTranscoder(0, -1, selectors));
    expectIllegalOrBounds(() -> new TextureBlockTranscoder(0, 0, null));
    expectIllegalOrBounds(() -> new TextureBlockTranscoder(0, 0, new int[15]));
    expectIllegalOrBounds(
        () ->
            new TextureBlockTranscoder(
                0, 0, new int[] {4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}));
    expectIllegalOrBounds(() -> block.transcode(null));
    expectIllegalOrBounds(() -> TextureBlockTranscoder.fromTranscoded(null));
    expectIllegalOrBounds(() -> TextureBlockTranscoder.fromTranscoded(new byte[8]));
    expectIllegalOrBounds(
        () -> TextureBlockTranscoder.fromTranscoded(new byte[] {9, 0, 0, 0, 0, 0, 0, 0, 0}));
  }

  @Test
  public void testVirtualTextureMipDelta() {
    final byte[] parent = {1, 2, 3, 4};
    final byte[] child = {1, 5, 3, 6};
    final byte[] delta = VirtualTextureMipDelta.delta(parent, child);
    assertArrayEquals(child, VirtualTextureMipDelta.apply(parent, delta));
    assertArrayEquals(parent, VirtualTextureMipDelta.apply(child, delta));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.delta(null, child));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.delta(parent, null));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.delta(parent, new byte[2]));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.apply(parent, null));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.apply(null, child));
    expectIllegalOrBounds(() -> VirtualTextureMipDelta.apply(parent, new byte[3]));
  }

  @Test
  public void testPoseSpaceDeformation() {
    final float[] identity = PoseSpaceDeformation.identity();
    assertArrayEquals(
        new float[] {2, 3, 4}, PoseSpaceDeformation.transformPoint(identity, 2, 3, 4), 0.0f);
    final float[] translation = {1, 0, 0, 10, 0, 1, 0, 20, 0, 0, 1, 30, 0, 0, 0, 1};
    final float[] mixed =
        PoseSpaceDeformation.blendMatrices(
            new float[][] {identity, translation}, new float[] {0.5f, 0.5f});
    assertArrayEquals(
        new float[] {6, 11, 16}, PoseSpaceDeformation.transformPoint(mixed, 1, 1, 1), 1.0e-5f);
    expectIllegalOrBounds(() -> PoseSpaceDeformation.blendMatrices(null, new float[0]));
    expectIllegalOrBounds(() -> PoseSpaceDeformation.blendMatrices(new float[0][], new float[0]));
    expectIllegalOrBounds(
        () -> PoseSpaceDeformation.blendMatrices(new float[][] {identity}, new float[0]));
    expectIllegalOrBounds(
        () -> PoseSpaceDeformation.blendMatrices(new float[][] {new float[3]}, new float[] {1}));
    expectIllegalOrBounds(
        () -> PoseSpaceDeformation.blendMatrices(new float[][] {identity}, new float[] {-1}));
    expectIllegalOrBounds(
        () -> PoseSpaceDeformation.blendMatrices(new float[][] {identity}, new float[] {0}));
    expectIllegalOrBounds(
        () ->
            PoseSpaceDeformation.blendMatrices(new float[][] {identity}, new float[] {Float.NaN}));
    expectIllegalOrBounds(() -> PoseSpaceDeformation.transformPoint(null, 0, 0, 0));
    expectIllegalOrBounds(() -> PoseSpaceDeformation.transformPoint(new float[3], 0, 0, 0));
    expectIllegalOrBounds(() -> PoseSpaceDeformation.transformPoint(new float[16], 0, 0, 0));
  }
}

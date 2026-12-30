/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.graphics;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.graphics.GaussianSplatLod;
import org.dcp.entities.graphics.QuaternionSpline;
import org.junit.Test;

public class GaussianSplatAndQuaternionTest {

  @Test
  public void testGaussianSplatMortonSortAndLodResiduals() {
    final GaussianSplatLod.Splat[] splats = {
      new GaussianSplatLod.Splat(
          new float[] {3, 0, 1}, new float[] {1, 1, 1}, 1, 0.5f, new float[] {1, 2, 3}),
      new GaussianSplatLod.Splat(
          new float[] {0, 0, 0}, new float[] {2, 2, 2}, 2, 0.8f, new float[] {2, 4, 6}),
      new GaussianSplatLod.Splat(
          new float[] {1, 2, 3}, new float[] {3, 3, 3}, 3, 0.3f, new float[] {3, 6, 9}),
      new GaussianSplatLod.Splat(
          new float[] {2, 1, 2}, new float[] {4, 4, 4}, 4, 0.9f, new float[] {4, 8, 12})
    };
    final GaussianSplatLod.Splat[] sorted = GaussianSplatLod.sortByMorton(splats);
    assertEquals(4, sorted.length);
    final GaussianSplatLod.Cluster[] clusters = GaussianSplatLod.buildClusters(splats, 2);
    assertEquals(2, clusters.length);
    for (final GaussianSplatLod.Cluster cluster : clusters) {
      assertEquals(2, cluster.childCount());
      final float[][] reconstructed = cluster.reconstructChildPositions();
      final GaussianSplatLod.Splat[] children = cluster.children();
      float maximumAbsoluteError = 0.0f;
      for (int child = 0; child < children.length; child++) {
        final float[] originalPosition = children[child].position();
        assertArrayEquals(originalPosition, reconstructed[child], 0.0f);
        for (int axis = 0; axis < 3; axis++) {
          maximumAbsoluteError =
              Math.max(
                  maximumAbsoluteError,
                  Math.abs(originalPosition[axis] - reconstructed[child][axis]));
        }
      }
      assertEquals(0.0f, maximumAbsoluteError, 0.0f);
      assertEquals(3, cluster.positionResiduals()[0].length);
    }
    assertEquals(0, GaussianSplatLod.buildClusters(new GaussianSplatLod.Splat[0], 2).length);
    expectIllegal(() -> GaussianSplatLod.sortByMorton(null));
    expectIllegal(() -> GaussianSplatLod.sortByMorton(new GaussianSplatLod.Splat[] {null}));
    expectIllegal(() -> GaussianSplatLod.buildClusters(null, 2));
    expectIllegal(() -> GaussianSplatLod.buildClusters(splats, 0));
    expectIllegal(
        () -> new GaussianSplatLod.Splat(new float[2], new float[3], 0, 0.5f, new float[3]));
    expectIllegal(
        () -> new GaussianSplatLod.Splat(new float[3], new float[2], 0, 0.5f, new float[3]));
    expectIllegal(() -> new GaussianSplatLod.Splat(new float[3], new float[3], 0, 0.5f, null));
    final float[] position = splats[0].position();
    position[0] = 99;
    assertTrue(splats[0].position()[0] == 3);
    expectIllegal(
        () ->
            GaussianSplatLod.buildClusters(
                new GaussianSplatLod.Splat[] {
                  new GaussianSplatLod.Splat(new float[3], new float[3], 0, 0.5f, new float[2]),
                  new GaussianSplatLod.Splat(new float[3], new float[3], 0, 0.5f, new float[3])
                },
                2));
  }

  @Test
  public void testQuaternionSplineSlerp() {
    final float[] identity = {0, 0, 0, 1};
    final float[] rotation = {
      0, (float) Math.sin(Math.PI / 4.0), 0, (float) Math.cos(Math.PI / 4.0)
    };
    assertArrayEquals(identity, QuaternionSpline.slerp(identity, rotation, 0.0), 1.0e-5f);
    assertArrayEquals(rotation, QuaternionSpline.slerp(identity, rotation, 1.0), 1.0e-5f);
    final float[] halfway = QuaternionSpline.slerp(identity, rotation, 0.5);
    final float norm =
        (float)
            Math.sqrt(
                halfway[0] * halfway[0]
                    + halfway[1] * halfway[1]
                    + halfway[2] * halfway[2]
                    + halfway[3] * halfway[3]);
    assertEquals(1.0f, norm, 1.0e-5f);
    assertTrue(halfway[1] > 0.0f && halfway[3] > 0.0f);
    final float[] negated = {0, -rotation[1], 0, -rotation[3]};
    final float[] sameArc = QuaternionSpline.slerp(identity, negated, 0.5);
    assertEquals(halfway[1], sameArc[1], 1.0e-5f);
    assertEquals(halfway[3], sameArc[3], 1.0e-5f);
    expectIllegal(() -> QuaternionSpline.slerp(null, rotation, 0.5));
    expectIllegal(() -> QuaternionSpline.slerp(identity, new float[3], 0.5));
    expectIllegal(() -> QuaternionSpline.slerp(identity, rotation, -0.1));
    expectIllegal(() -> QuaternionSpline.slerp(identity, rotation, 1.1));
    expectIllegal(() -> QuaternionSpline.slerp(new float[4], rotation, 0.5));
  }
}

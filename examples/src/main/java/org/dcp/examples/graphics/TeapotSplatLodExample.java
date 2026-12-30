/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import java.io.IOException;
import org.dcp.entities.graphics.GaussianSplatLod;
import org.dcp.entities.graphics.SplatAttributeAtlas;

/**
 * Real-world 3D Gaussian-splat LOD showcase built from the public Utah teapot mesh.
 *
 * <p>Each teapot vertex becomes a splat with synthetic scale/opacity/DC attributes; vertices are
 * Morton-sorted, clustered into parent proxies with child residuals, and packed into a wavelet
 * attribute atlas.
 */
public final class TeapotSplatLodExample {

  public static final class Result {
    public final int splatCount;
    public final int clusterCount;
    public final int atlasWidth;
    public final int atlasHeight;
    public final boolean residualsExact;
    public final double waveletError;

    Result(
        final int splatCount,
        final int clusterCount,
        final int atlasWidth,
        final int atlasHeight,
        final boolean residualsExact,
        final double waveletError) {
      this.splatCount = splatCount;
      this.clusterCount = clusterCount;
      this.atlasWidth = atlasWidth;
      this.atlasHeight = atlasHeight;
      this.residualsExact = residualsExact;
      this.waveletError = waveletError;
    }
  }

  private TeapotSplatLodExample() {}

  static GaussianSplatLod.Splat[] loadSplats(final double[][] vertices) {
    final GaussianSplatLod.Splat[] splats = new GaussianSplatLod.Splat[vertices.length];
    for (int index = 0; index < splats.length; index++) {
      final float[] vertex = {
        (float) vertices[index][0], (float) vertices[index][1], (float) vertices[index][2]
      };
      splats[index] =
          new GaussianSplatLod.Splat(
              vertex,
              new float[] {0.05f, 0.05f, 0.05f},
              0,
              0.8f,
              new float[] {vertex[0], vertex[1], vertex[2]});
    }
    return splats;
  }

  public static Result run() throws IOException {
    final double[][] vertices = TeapotObj.load().vertices;
    final GaussianSplatLod.Splat[] splats = loadSplats(vertices);
    final GaussianSplatLod.Cluster[] clusters = GaussianSplatLod.buildClusters(splats, 32);
    boolean exact = true;
    for (final GaussianSplatLod.Cluster cluster : clusters) {
      final float[][] reconstructed = cluster.reconstructChildPositions();
      final GaussianSplatLod.Splat[] children = cluster.children();
      for (int index = 0; exact && index < children.length; index++) {
        final float[] expected = children[index].position();
        for (int axis = 0; axis < 3; axis++) {
          if (Math.abs(expected[axis] - reconstructed[index][axis]) > 1.0e-5f) {
            exact = false;
            break;
          }
        }
      }
    }
    final SplatAttributeAtlas atlas = SplatAttributeAtlas.fromSplats(splats);
    final SplatAttributeAtlas inverse = atlas.waveletForward().waveletInverse();
    double maxError = 0.0;
    for (int channel = 0; channel < atlas.channels(); channel++) {
      final float[] original = atlas.plane(channel);
      final float[] restored = inverse.plane(channel);
      for (int index = 0; index < original.length; index++) {
        maxError = Math.max(maxError, Math.abs(original[index] - restored[index]));
      }
    }
    return new Result(
        splats.length, clusters.length, atlas.width(), atlas.height(), exact, maxError);
  }

  public static void main(final String[] args) throws IOException {
    final Result result = run();
    System.out.printf(
        "Teapot splat LOD: splats=%d clusters=%d atlas=%dx%d residualsExact=%s waveletMaxError=%.6f%n",
        result.splatCount,
        result.clusterCount,
        result.atlasWidth,
        result.atlasHeight,
        result.residualsExact,
        result.waveletError);
  }
}

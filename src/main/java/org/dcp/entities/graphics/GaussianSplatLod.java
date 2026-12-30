/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 3D Gaussian splat cluster-LOD primitives: Morton ordering and parent proxy splats with child
 * position residuals.
 *
 * <p>Clusters are built from Morton-sorted splats. Each parent stores the unweighted arithmetic
 * means of child position, scale, opacity and spherical-harmonic coefficients; spherical harmonics
 * are not opacity-weighted. The parent rotation is the first child's packed rotation unchanged, not
 * a mean or best-fit rotation. Only child position residuals are stored; scale and rotation
 * residuals are not stored and reconstruct child positions as parent position plus residual.
 * Attributes are immutable defensive copies and instances carry no shared mutable state.
 */
public final class GaussianSplatLod {

  private static final int SPATIAL_COMPONENTS = 3;

  /** Immutable Gaussian splat subset used for LOD clustering. */
  public static final class Splat {
    private final float[] position;
    private final float[] scale;
    private final int packedRotation;
    private final float opacity;
    private final float[] sphericalHarmonics;

    public Splat(
        final float[] position,
        final float[] scale,
        final int packedRotation,
        final float opacity,
        final float[] sphericalHarmonics) {
      if (position == null || position.length != SPATIAL_COMPONENTS) {
        throw new IllegalArgumentException(
            "Position must contain " + SPATIAL_COMPONENTS + " components.");
      }
      if (scale == null || scale.length != SPATIAL_COMPONENTS) {
        throw new IllegalArgumentException(
            "Scale must contain " + SPATIAL_COMPONENTS + " components.");
      }
      if (sphericalHarmonics == null) {
        throw new IllegalArgumentException("Spherical harmonics must not be null.");
      }
      this.position = position.clone();
      this.scale = scale.clone();
      this.packedRotation = packedRotation;
      this.opacity = opacity;
      this.sphericalHarmonics = sphericalHarmonics.clone();
    }

    public float[] position() {
      return position.clone();
    }

    public float[] scale() {
      return scale.clone();
    }

    public int packedRotation() {
      return packedRotation;
    }

    public float opacity() {
      return opacity;
    }

    public float[] sphericalHarmonics() {
      return sphericalHarmonics.clone();
    }
  }

  /** Immutable cluster with parent proxy and exact child position residuals. */
  public static final class Cluster {
    private final Splat parent;
    private final Splat[] children;
    private final float[][] positionResiduals;

    private Cluster(final Splat parent, final Splat[] children, final float[][] positionResiduals) {
      this.parent = parent;
      this.children = children.clone();
      this.positionResiduals = new float[positionResiduals.length][];
      for (int index = 0; index < positionResiduals.length; index++) {
        this.positionResiduals[index] = positionResiduals[index].clone();
      }
    }

    public Splat parent() {
      return parent;
    }

    public int childCount() {
      return children.length;
    }

    public Splat[] children() {
      return children.clone();
    }

    public float[][] positionResiduals() {
      final float[][] copy = new float[positionResiduals.length][];
      for (int index = 0; index < positionResiduals.length; index++) {
        copy[index] = positionResiduals[index].clone();
      }
      return copy;
    }

    /** Reconstructs exact child positions as parent position plus residual. */
    public float[][] reconstructChildPositions() {
      final float[] parentPosition = parent.position;
      final float[][] positions = new float[positionResiduals.length][SPATIAL_COMPONENTS];
      for (int index = 0; index < positionResiduals.length; index++) {
        for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
          positions[index][axis] = parentPosition[axis] + positionResiduals[index][axis];
        }
      }
      return positions;
    }
  }

  private GaussianSplatLod() {}

  public static Splat[] sortByMorton(final Splat[] splats) {
    if (splats == null) throw new IllegalArgumentException("Splats must not be null.");
    if (splats.length == 0) return new Splat[0];
    for (final Splat splat : splats) {
      if (splat == null) throw new IllegalArgumentException("Splat must not be null.");
    }
    final float[] minimum = {
      Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY
    };
    final float[] maximum = {
      Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY
    };
    for (final Splat splat : splats) {
      final float[] position = splat.position;
      for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
        minimum[axis] = Math.min(minimum[axis], position[axis]);
        maximum[axis] = Math.max(maximum[axis], position[axis]);
      }
    }
    final int[] x = new int[splats.length];
    final int[] y = new int[splats.length];
    final int[] z = new int[splats.length];
    final int maximumCoordinate = (1 << Morton3D.BITS_PER_COORDINATE) - 1;
    for (int index = 0; index < splats.length; index++) {
      final float[] position = splats[index].position;
      x[index] = quantize(position[0], minimum[0], maximum[0], maximumCoordinate);
      y[index] = quantize(position[1], minimum[1], maximum[1], maximumCoordinate);
      z[index] = quantize(position[2], minimum[2], maximum[2], maximumCoordinate);
    }
    final int[] order = Morton3D.sortOrder(x, y, z);
    final Splat[] sorted = new Splat[splats.length];
    for (int index = 0; index < order.length; index++) sorted[index] = splats[order[index]];
    return sorted;
  }

  public static Cluster[] buildClusters(final Splat[] splats, final int clusterSize) {
    if (splats == null) throw new IllegalArgumentException("Splats must not be null.");
    if (clusterSize <= 0) {
      throw new IllegalArgumentException("Cluster size must be positive: " + clusterSize);
    }
    if (splats.length == 0) return new Cluster[0];
    final Splat[] sorted = sortByMorton(splats);
    final List<Cluster> clusters = new ArrayList<>();
    for (int start = 0; start < sorted.length; start += clusterSize) {
      final int end = Math.min(sorted.length, start + clusterSize);
      clusters.add(buildCluster(sorted, start, end));
    }
    return clusters.toArray(new Cluster[0]);
  }

  private static Cluster buildCluster(final Splat[] sorted, final int start, final int end) {
    final int count = end - start;
    double[] position = new double[SPATIAL_COMPONENTS];
    double[] scale = new double[SPATIAL_COMPONENTS];
    double opacity = 0.0;
    final int harmonicCount = sorted[start].sphericalHarmonics.length;
    final double[] harmonics = new double[harmonicCount];
    for (int index = start; index < end; index++) {
      final Splat splat = sorted[index];
      if (splat.sphericalHarmonics.length != harmonicCount) {
        throw new IllegalArgumentException("Splat spherical-harmonic lengths must match.");
      }
      for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
        position[axis] += splat.position[axis];
        scale[axis] += splat.scale[axis];
      }
      opacity += splat.opacity;
      for (int harmonic = 0; harmonic < harmonicCount; harmonic++) {
        harmonics[harmonic] += splat.sphericalHarmonics[harmonic];
      }
    }
    final float[] parentPosition = new float[SPATIAL_COMPONENTS];
    final float[] parentScale = new float[SPATIAL_COMPONENTS];
    final float[] parentHarmonics = new float[harmonicCount];
    for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
      parentPosition[axis] = (float) (position[axis] / count);
      parentScale[axis] = (float) (scale[axis] / count);
    }
    for (int harmonic = 0; harmonic < harmonicCount; harmonic++) {
      parentHarmonics[harmonic] = (float) (harmonics[harmonic] / count);
    }
    final Splat parent =
        new Splat(
            parentPosition,
            parentScale,
            sorted[start].packedRotation,
            (float) (opacity / count),
            parentHarmonics);
    final Splat[] children = Arrays.copyOfRange(sorted, start, end);
    final float[][] residuals = new float[count][SPATIAL_COMPONENTS];
    for (int index = 0; index < count; index++) {
      final float[] childPosition = sorted[start + index].position;
      for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
        residuals[index][axis] = childPosition[axis] - parentPosition[axis];
      }
    }
    return new Cluster(parent, children, residuals);
  }

  private static int quantize(
      final float value, final float minimum, final float maximum, final int maximumCoordinate) {
    final float span = maximum - minimum;
    if (span == 0.0f) return 0;
    final float normalized = (value - minimum) / span;
    return Math.max(0, Math.min(maximumCoordinate, Math.round(normalized * maximumCoordinate)));
  }
}

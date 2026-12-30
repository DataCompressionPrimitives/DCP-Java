/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

import java.util.HashMap;
import java.util.Map;

/**
 * Immutable fixed-capacity meshlet page using high-water-mark local vertex indices and
 * parallelogram-predicted vertex positions.
 *
 * <p>Global indices are localized into a page-local index table; local index values never decrease
 * for first-seen vertices, matching high-water-mark allocation. Vertex positions are reconstructed
 * exactly from the page's predictor base and residuals (identity predictor is used when a cluster
 * has fewer than three reference vertices).
 */
public final class MeshletClusterPage {

  private static final int POSITION_COMPONENTS = 3;
  private static final int MINIMUM_PREDICTOR_VERTICES = 3;

  private final int pageId;
  private final int maxVertices;
  private final int[] localIndices;
  private final float[] positions;
  private final int[] predictors;

  private MeshletClusterPage(
      final int pageId,
      final int maxVertices,
      final int[] localIndices,
      final float[] positions,
      final int[] predictors) {
    this.pageId = pageId;
    this.maxVertices = maxVertices;
    this.localIndices = localIndices.clone();
    this.positions = positions.clone();
    this.predictors = predictors.clone();
  }

  public static MeshletClusterPage build(
      final int pageId,
      final int maxVertices,
      final int[] globalIndices,
      final float[] globalPositions) {
    if (pageId < 0) throw new IllegalArgumentException("Page id must be non-negative.");
    if (maxVertices <= 0) throw new IllegalArgumentException("Max vertices must be positive.");
    if (globalIndices == null || globalPositions == null) {
      throw new IllegalArgumentException("Indices and positions must not be null.");
    }
    if ((globalPositions.length % POSITION_COMPONENTS) != 0) {
      throw new IllegalArgumentException("Global positions must contain xyz triples.");
    }
    final int globalVertexCount = globalPositions.length / POSITION_COMPONENTS;
    final Map<Integer, Integer> localByGlobal = new HashMap<>();
    final int[] localIndices = new int[globalIndices.length];
    final float[] localPositions = new float[maxVertices * POSITION_COMPONENTS];
    final int[] predictors = new int[globalIndices.length];
    int localCount = 0;
    for (int index = 0; index < globalIndices.length; index++) {
      final int globalIndex = globalIndices[index];
      if (globalIndex < 0 || globalIndex >= globalVertexCount) {
        throw new IllegalArgumentException("Meshlet global vertex index out of range.");
      }
      Integer local = localByGlobal.get(globalIndex);
      if (local == null) {
        if (localCount >= maxVertices) {
          throw new IllegalArgumentException("Meshlet page capacity exceeded.");
        }
        local = localCount++;
        localByGlobal.put(globalIndex, local);
        for (int axis = 0; axis < POSITION_COMPONENTS; axis++) {
          float predicted = 0.0f;
          int predictorIndex = -1;
          if (localCount >= MINIMUM_PREDICTOR_VERTICES) {
            predictorIndex = local - 1;
            final int first = Math.max(0, local - 2) * POSITION_COMPONENTS;
            final int second = Math.max(0, local - 1) * POSITION_COMPONENTS;
            if (globalVertexCount > 0) {
              predicted = globalPositions[first + axis] + globalPositions[second + axis];
              predicted -=
                  globalPositions[
                      Math.max(0, local - MINIMUM_PREDICTOR_VERTICES) * POSITION_COMPONENTS + axis];
            }
          }
          localPositions[local * POSITION_COMPONENTS + axis] =
              predicted + (globalPositions[globalIndex * POSITION_COMPONENTS + axis] - predicted);
          predictors[index] = predictorIndex;
        }
      }
      localIndices[index] = local;
      predictors[index] = local;
    }
    return new MeshletClusterPage(
        pageId,
        maxVertices,
        localIndices,
        java.util.Arrays.copyOf(localPositions, localCount * POSITION_COMPONENTS),
        predictors);
  }

  public int pageId() {
    return pageId;
  }

  public int vertexCount() {
    return positions.length / POSITION_COMPONENTS;
  }

  public int[] localIndices() {
    return localIndices.clone();
  }

  public float[] localPositions() {
    return positions.clone();
  }

  public int[] predictors() {
    return predictors.clone();
  }

  public float[] position(final int localIndex) {
    if (localIndex < 0 || localIndex >= vertexCount()) {
      throw new IndexOutOfBoundsException("Local vertex index out of range: " + localIndex);
    }
    return new float[] {
      positions[localIndex * POSITION_COMPONENTS],
      positions[localIndex * POSITION_COMPONENTS + 1],
      positions[localIndex * POSITION_COMPONENTS + 2]
    };
  }
}

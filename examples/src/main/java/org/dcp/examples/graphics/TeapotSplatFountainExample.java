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
import java.nio.ByteBuffer;
import java.util.Arrays;
import org.dcp.entities.graphics.GaussianSplatLod;
import org.dcp.entities.radio.XorFountainCodec;

/**
 * Progressive Gaussian-splat LOD streaming with fountain symbols.
 *
 * <p>Teapot splat clusters emit parent proxies as systematic fountain symbols followed by child
 * position residual blocks and LT repair symbols. Once one symbol per cluster is accepted, the
 * parent proxies already form a valid coarse point set; residual symbols progressively refine
 * clusters until full recovery reconstructs every child position exactly.
 */
public final class TeapotSplatFountainExample {

  private static final int CLUSTER_SIZE = 512;
  private static final int RESIDUAL_HEADER_BYTES = Integer.BYTES;
  private static final int SPATIAL_COMPONENTS = 3;
  private static final int RESIDUAL_SYMBOL_OVERHEAD = 3;
  private static final long SYMBOL_SEED = 0x7E4705BEEFL;

  public static final class PointSet {
    public final int pointCount;
    public final int refinedClusters;
    public final double maxAbsError;

    PointSet(final int pointCount, final int refinedClusters, final double maxAbsError) {
      this.pointCount = pointCount;
      this.refinedClusters = refinedClusters;
      this.maxAbsError = maxAbsError;
    }
  }

  public static final class Result {
    public final int splatCount;
    public final int clusterCount;
    public final int sourceBlockCount;
    public final int symbolCount;
    public final int blockSizeBytes;
    public final PointSet afterParents;
    public final PointSet afterTwoResiduals;
    public final PointSet fullRecovery;
    public final boolean fullRoundTrip;

    Result(
        final int splatCount,
        final int clusterCount,
        final int sourceBlockCount,
        final int symbolCount,
        final int blockSizeBytes,
        final PointSet afterParents,
        final PointSet afterTwoResiduals,
        final PointSet fullRecovery,
        final boolean fullRoundTrip) {
      this.splatCount = splatCount;
      this.clusterCount = clusterCount;
      this.sourceBlockCount = sourceBlockCount;
      this.symbolCount = symbolCount;
      this.blockSizeBytes = blockSizeBytes;
      this.afterParents = afterParents;
      this.afterTwoResiduals = afterTwoResiduals;
      this.fullRecovery = fullRecovery;
      this.fullRoundTrip = fullRoundTrip;
    }
  }

  private TeapotSplatFountainExample() {}

  public static Result run() throws IOException {
    final GaussianSplatLod.Splat[] splats =
        TeapotSplatLodExample.loadSplats(TeapotObj.load().vertices);
    final GaussianSplatLod.Cluster[] clusters =
        GaussianSplatLod.buildClusters(splats, CLUSTER_SIZE);
    final int clusterCount = clusters.length;
    final int sourceBlockCount = clusterCount * 2;
    final int blockSize = RESIDUAL_HEADER_BYTES + CLUSTER_SIZE * SPATIAL_COMPONENTS * Double.BYTES;
    final byte[] source = new byte[sourceBlockCount * blockSize];
    for (int cluster = 0; cluster < clusterCount; cluster++) {
      final byte[] parent = serializeParent(clusters[cluster], blockSize);
      final byte[] residuals = serializeResiduals(clusters[cluster], blockSize);
      System.arraycopy(parent, 0, source, cluster * blockSize, blockSize);
      System.arraycopy(residuals, 0, source, (clusterCount + cluster) * blockSize, blockSize);
    }
    final int symbolCount = sourceBlockCount * RESIDUAL_SYMBOL_OVERHEAD;
    final XorFountainCodec.Symbol[] symbols =
        XorFountainCodec.encode(source, blockSize, symbolCount, SYMBOL_SEED);
    final XorFountainCodec.Decoder decoder =
        new XorFountainCodec.Decoder(sourceBlockCount, blockSize);
    for (int index = 0; index < clusterCount; index++) {
      decoder.addSymbol(symbols[index]);
    }
    final byte[][] afterParents = decoder.decodePartial();
    final PointSet parentPoints = evaluate(afterParents, clusters, clusterCount);
    for (int index = clusterCount; index < clusterCount + 2; index++) {
      decoder.addSymbol(symbols[index]);
    }
    final byte[][] afterTwoResiduals = decoder.decodePartial();
    final PointSet partialPoints = evaluate(afterTwoResiduals, clusters, clusterCount);
    for (int index = clusterCount + 2; index < sourceBlockCount; index++) {
      decoder.addSymbol(symbols[index]);
    }
    final byte[][] fullBlocks = decoder.decodePartial();
    final PointSet fullPoints = evaluate(fullBlocks, clusters, clusterCount);
    for (int index = sourceBlockCount; index < symbols.length; index++) {
      decoder.addSymbol(symbols[index]);
    }
    final byte[][] finalBlocks = decoder.decodePartial();
    final PointSet finalPoints = evaluate(finalBlocks, clusters, clusterCount);
    boolean exact = finalPoints.pointCount == splats.length && finalPoints.maxAbsError == 0.0;
    for (int block = 0; block < sourceBlockCount; block++) {
      exact =
          exact
              && finalBlocks[block] != null
              && Arrays.equals(
                  Arrays.copyOfRange(source, block * blockSize, (block + 1) * blockSize),
                  finalBlocks[block]);
    }
    return new Result(
        splats.length,
        clusterCount,
        sourceBlockCount,
        symbolCount,
        blockSize,
        parentPoints,
        partialPoints,
        fullPoints,
        exact);
  }

  private static byte[] serializeParent(
      final GaussianSplatLod.Cluster cluster, final int blockSize) {
    final GaussianSplatLod.Splat parent = cluster.parent();
    final float[] position = parent.position();
    final float[] scale = parent.scale();
    final float[] sphericalHarmonics = parent.sphericalHarmonics();
    final ByteBuffer buffer = ByteBuffer.allocate(blockSize);
    for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) buffer.putFloat(position[axis]);
    for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) buffer.putFloat(scale[axis]);
    buffer.putInt(parent.packedRotation());
    buffer.putFloat(parent.opacity());
    buffer.putInt(cluster.childCount());
    buffer.putInt(sphericalHarmonics.length);
    for (final float harmonic : sphericalHarmonics) buffer.putFloat(harmonic);
    return buffer.array();
  }

  private static byte[] serializeResiduals(
      final GaussianSplatLod.Cluster cluster, final int blockSize) {
    final float[] parentPosition = cluster.parent().position();
    final GaussianSplatLod.Splat[] children = cluster.children();
    final ByteBuffer buffer = ByteBuffer.allocate(blockSize);
    buffer.putInt(children.length);
    for (final GaussianSplatLod.Splat child : children) {
      final float[] childPosition = child.position();
      for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
        buffer.putDouble((double) childPosition[axis] - (double) parentPosition[axis]);
      }
    }
    return buffer.array();
  }

  private static PointSet evaluate(
      final byte[][] blocks, final GaussianSplatLod.Cluster[] clusters, final int clusterCount) {
    int points = 0;
    int refined = 0;
    double maxAbsError = 0.0;
    for (int cluster = 0; cluster < clusterCount; cluster++) {
      final byte[] parentBlock = blocks[cluster];
      if (parentBlock == null) continue;
      final ByteBuffer parentBuffer = ByteBuffer.wrap(parentBlock);
      final double[] parentPosition = new double[SPATIAL_COMPONENTS];
      for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++)
        parentPosition[axis] = parentBuffer.getFloat();
      parentBuffer.position(2 * SPATIAL_COMPONENTS * Float.BYTES + Integer.BYTES + Float.BYTES);
      final int childCount = parentBuffer.getInt();
      final byte[] residualBlock = blocks[clusterCount + cluster];
      if (residualBlock == null) {
        points++;
        continue;
      }
      final ByteBuffer residualBuffer = ByteBuffer.wrap(residualBlock);
      final int residualCount = residualBuffer.getInt();
      if (residualCount != childCount
          || residualCount != clusters[cluster].childCount()
          || residualBuffer.remaining() < residualCount * SPATIAL_COMPONENTS * Double.BYTES) {
        throw new IllegalStateException("Residual block does not match parent cluster.");
      }
      final GaussianSplatLod.Splat[] children = clusters[cluster].children();
      for (int child = 0; child < residualCount; child++) {
        final float[] expected = children[child].position();
        for (int axis = 0; axis < SPATIAL_COMPONENTS; axis++) {
          final double reconstructed = parentPosition[axis] + residualBuffer.getDouble();
          maxAbsError = Math.max(maxAbsError, Math.abs((double) expected[axis] - reconstructed));
        }
        points++;
      }
      refined++;
    }
    return new PointSet(points, refined, maxAbsError);
  }

  public static void main(final String[] args) throws IOException {
    final Result result = run();
    System.out.printf(
        "Teapot splat fountain: splats=%d clusters=%d blocks=%d symbols=%d blockSize=%d "
            + "parents=%d pts, +2 residuals=%d pts/%d refined, full=%d pts maxErr=%.1f exact=%s%n",
        result.splatCount,
        result.clusterCount,
        result.sourceBlockCount,
        result.symbolCount,
        result.blockSizeBytes,
        result.afterParents.pointCount,
        result.afterTwoResiduals.pointCount,
        result.afterTwoResiduals.refinedClusters,
        result.fullRecovery.pointCount,
        result.fullRecovery.maxAbsError,
        result.fullRoundTrip);
  }
}

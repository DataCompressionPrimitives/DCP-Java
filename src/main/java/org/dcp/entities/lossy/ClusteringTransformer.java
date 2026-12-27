/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** One-dimensional k-means clustering transformer storing centroids and cluster assignments. */
public final class ClusteringTransformer {

  private ClusteringTransformer() {}

  public static byte[] encode(final double[] values, final int clusterCount, final int iterations) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (clusterCount < 1 || clusterCount > 256) {
      throw new IllegalArgumentException(
          String.format("Cluster count must be 1-256: %d", clusterCount));
    }
    if (iterations < 0) {
      throw new IllegalArgumentException("Iterations cannot be negative.");
    }
    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    for (final double value : values) {
      minimum = Math.min(minimum, value);
      maximum = Math.max(maximum, value);
    }
    if (values.length == 0) {
      minimum = 0.0;
      maximum = 0.0;
    }
    final int actualClusters = Math.max(1, Math.min(clusterCount, values.length));
    final double[] centroids = new double[actualClusters];
    for (int index = 0; index < actualClusters; index++) {
      centroids[index] =
          actualClusters == 1
              ? (minimum + maximum) / 2.0
              : minimum + ((maximum - minimum) * index) / (actualClusters - 1);
    }
    final int[] assignments = new int[values.length];
    for (int iteration = 0; iteration < iterations; iteration++) {
      final double[] sums = new double[actualClusters];
      final int[] counts = new int[actualClusters];
      for (int index = 0; index < values.length; index++) {
        final int assignment = nearest(centroids, values[index]);
        assignments[index] = assignment;
        sums[assignment] += values[index];
        counts[assignment]++;
      }
      for (int cluster = 0; cluster < actualClusters; cluster++) {
        if (counts[cluster] > 0) {
          centroids[cluster] = sums[cluster] / counts[cluster];
        }
      }
    }
    for (int index = 0; index < values.length; index++) {
      assignments[index] = nearest(centroids, values[index]);
    }
    final int bitsPerCluster =
        actualClusters <= 1 ? 1 : 32 - Integer.numberOfLeadingZeros(actualClusters - 1);
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, values.length);
    LossyCodecSupport.writeInt(out, actualClusters);
    LossyCodecSupport.writeInt(out, bitsPerCluster);
    for (final double centroid : centroids) {
      LossyCodecSupport.writeDouble(out, centroid);
    }
    for (int index = 0; index < values.length; index++) {
      LossyCodecSupport.writeUnsigned(out, assignments[index], bitsPerCluster);
    }
    return out.toByteArray();
  }

  private static int nearest(final double[] centroids, final double value) {
    int bestIndex = 0;
    double bestDistance = Math.abs(value - centroids[0]);
    for (int index = 1; index < centroids.length; index++) {
      final double distance = Math.abs(value - centroids[index]);
      if (distance < bestDistance) {
        bestDistance = distance;
        bestIndex = index;
      }
    }
    return bestIndex;
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int count = LossyCodecSupport.readInt(in);
    final int clusterCount = LossyCodecSupport.readInt(in);
    final int bitsPerCluster = LossyCodecSupport.readInt(in);
    if (count < 0
        || clusterCount < 1
        || clusterCount > 256
        || bitsPerCluster < 1
        || bitsPerCluster > 8) {
      throw new IllegalArgumentException("Invalid clustering header.");
    }
    final double[] centroids = new double[clusterCount];
    for (int index = 0; index < clusterCount; index++) {
      centroids[index] = LossyCodecSupport.readDouble(in);
    }
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      final int cluster = (int) LossyCodecSupport.readUnsigned(in, bitsPerCluster);
      if (cluster < 0 || cluster >= clusterCount) {
        throw new IllegalArgumentException(
            String.format("Cluster index out of range: %d", cluster));
      }
      result[index] = centroids[cluster];
    }
    return result;
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import java.io.ByteArrayOutputStream;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/** Vector quantizer using k-means codebook training and index assignment. */
public final class VectorQuantizer {

  private VectorQuantizer() {}

  public static byte[] encode(
      final double[][] vectors, final int codebookSize, final int iterations) {
    if (vectors == null) throw new IllegalArgumentException("Vectors must not be null.");
    if (vectors.length == 0) {
      final ByteArrayOutputStream output = new ByteArrayOutputStream();
      final BitOutputStream out = LossyCodecSupport.outputStream(output);
      LossyCodecSupport.writeInt32(out, 0);
      LossyCodecSupport.writeInt32(out, 0);
      LossyCodecSupport.writeInt32(out, 1);
      return LossyCodecSupport.finish(output, out);
    }
    final int dimension = vectors[0].length;
    if (dimension == 0) throw new IllegalArgumentException("Vector dimension must be positive.");
    if (codebookSize < 1 || codebookSize > 256) {
      throw new IllegalArgumentException(
          String.format("Codebook size must be 1-256: %d", codebookSize));
    }
    if (iterations < 0) throw new IllegalArgumentException("Iterations cannot be negative.");
    final int actualSize = Math.min(codebookSize, vectors.length);
    final double[][] centroids = new double[actualSize][dimension];
    for (int cluster = 0; cluster < actualSize; cluster++) {
      System.arraycopy(vectors[cluster], 0, centroids[cluster], 0, dimension);
    }
    final int[] assignments = new int[vectors.length];
    for (int iteration = 0; iteration < iterations; iteration++) {
      final double[][] sums = new double[actualSize][dimension];
      final int[] counts = new int[actualSize];
      for (int index = 0; index < vectors.length; index++) {
        final int nearest = nearest(centroids, vectors[index]);
        assignments[index] = nearest;
        counts[nearest]++;
        for (int dim = 0; dim < dimension; dim++) {
          sums[nearest][dim] += vectors[index][dim];
        }
      }
      for (int cluster = 0; cluster < actualSize; cluster++) {
        if (counts[cluster] > 0) {
          for (int dim = 0; dim < dimension; dim++) {
            centroids[cluster][dim] = sums[cluster][dim] / counts[cluster];
          }
        }
      }
    }
    for (int index = 0; index < vectors.length; index++) {
      assignments[index] = nearest(centroids, vectors[index]);
    }
    final int bitsPerIndex =
        actualSize <= 1 ? 1 : 32 - Integer.numberOfLeadingZeros(actualSize - 1);
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream out = LossyCodecSupport.outputStream(output);
    LossyCodecSupport.writeInt32(out, vectors.length);
    LossyCodecSupport.writeInt32(out, dimension);
    LossyCodecSupport.writeInt32(out, actualSize);
    LossyCodecSupport.writeInt32(out, bitsPerIndex);
    for (final double[] centroid : centroids) {
      for (final double value : centroid) {
        LossyCodecSupport.writeDouble(out, value);
      }
    }
    for (int index = 0; index < vectors.length; index++) {
      BitUtil.writeUnsignedLong(out, assignments[index], bitsPerIndex);
    }
    return LossyCodecSupport.finish(output, out);
  }

  private static int nearest(final double[][] centroids, final double[] vector) {
    int bestIndex = 0;
    double bestDistance = distance(centroids[0], vector);
    for (int index = 1; index < centroids.length; index++) {
      final double distance = distance(centroids[index], vector);
      if (distance < bestDistance) {
        bestDistance = distance;
        bestIndex = index;
      }
    }
    return bestIndex;
  }

  private static double distance(final double[] first, final double[] second) {
    double sum = 0.0;
    for (int dim = 0; dim < first.length; dim++) {
      final double difference = first[dim] - second[dim];
      sum += difference * difference;
    }
    return sum;
  }

  public static double[][] decode(final byte[] encoded) {
    final BitInputStream in = LossyCodecSupport.inputStream(encoded);
    final int vectorCount = LossyCodecSupport.readInt32(in);
    final int dimension = LossyCodecSupport.readInt32(in);
    final int codebookSize = LossyCodecSupport.readInt32(in);
    if (vectorCount == 0 && dimension == 0) {
      return new double[0][];
    }
    if (vectorCount < 0 || dimension < 1 || codebookSize < 1 || codebookSize > 256) {
      throw new IllegalArgumentException("Invalid vector quantizer header.");
    }
    final int bitsPerIndex = LossyCodecSupport.readInt32(in);
    if (bitsPerIndex < 1 || bitsPerIndex > 8) {
      throw new IllegalArgumentException("Invalid vector index width.");
    }
    final double[][] centroids = new double[codebookSize][dimension];
    for (int cluster = 0; cluster < codebookSize; cluster++) {
      for (int dim = 0; dim < dimension; dim++) {
        centroids[cluster][dim] = LossyCodecSupport.readDouble(in);
      }
    }
    final double[][] result = new double[vectorCount][dimension];
    for (int index = 0; index < vectorCount; index++) {
      final int cluster = (int) BitUtil.readUnsignedLong(in, bitsPerIndex);
      if (cluster < 0 || cluster >= codebookSize) {
        throw new IllegalArgumentException(String.format("Vector index out of range: %d", cluster));
      }
      System.arraycopy(centroids[cluster], 0, result[index], 0, dimension);
    }
    return result;
  }
}

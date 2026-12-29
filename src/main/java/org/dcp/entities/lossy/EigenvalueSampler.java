/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Eigenvalue (PCA-style) sampler using iterative power iteration and deflation. */
public final class EigenvalueSampler {

  private static final int POWER_ITERATIONS = 64;

  private EigenvalueSampler() {}

  private static final class Projection {
    final int rows;
    final int dimension;
    final int components;
    final double[] mean;
    final double[][] basis;
    final double[][] projections;

    Projection(
        final int rows,
        final int dimension,
        final int components,
        final double[] mean,
        final double[][] basis,
        final double[][] projections) {
      this.rows = rows;
      this.dimension = dimension;
      this.components = components;
      this.mean = mean;
      this.basis = basis;
      this.projections = projections;
    }
  }

  public static double[][] sample(final double[][] data, final int components) {
    final Projection projection = computeProjection(data, components);
    return reconstruct(
        projection.rows,
        projection.dimension,
        projection.components,
        projection.mean,
        projection.basis,
        projection.projections);
  }

  public static void writeTo(
      final BitOutputStream out, final double[][] data, final int components) {
    final Projection projection = computeProjection(data, components);
    BitStreamCodecSupport.writeInt(out, projection.rows);
    BitStreamCodecSupport.writeInt(out, projection.dimension);
    BitStreamCodecSupport.writeInt(out, projection.components);
    if (projection.rows == 0 && projection.dimension == 0) return;
    BitStreamCodecSupport.writeDoubles(out, projection.mean);
    for (final double[] vector : projection.basis) BitStreamCodecSupport.writeDoubles(out, vector);
    for (final double[] values : projection.projections) {
      BitStreamCodecSupport.writeDoubles(out, values);
    }
  }

  public static double[][] readFrom(final BitInputStream in) {
    final int rows = BitStreamCodecSupport.readInt(in);
    final int dimension = BitStreamCodecSupport.readInt(in);
    final int components = BitStreamCodecSupport.readInt(in);
    if (rows == 0 && dimension == 0) {
      return new double[0][];
    }
    if (rows < 0 || dimension < 1 || components < 0 || components > dimension) {
      throw new IllegalArgumentException("Invalid eigenvalue sampler header.");
    }
    final double[] mean = BitStreamCodecSupport.readDoubles(in);
    if (mean.length != dimension) throw new IllegalArgumentException("Invalid mean dimension.");
    final double[][] basis = new double[components][dimension];
    for (int component = 0; component < components; component++) {
      basis[component] = BitStreamCodecSupport.readDoubles(in);
      if (basis[component].length != dimension) {
        throw new IllegalArgumentException("Invalid basis vector dimension.");
      }
    }
    final double[][] projections = new double[rows][];
    for (int row = 0; row < rows; row++) {
      projections[row] = BitStreamCodecSupport.readDoubles(in);
      if (projections[row].length != components) {
        throw new IllegalArgumentException("Invalid projection dimension.");
      }
    }
    return reconstruct(rows, dimension, components, mean, basis, projections);
  }

  private static double[][] reconstruct(
      final int rows,
      final int dimension,
      final int components,
      final double[] mean,
      final double[][] basis,
      final double[][] projections) {
    final double[][] result = new double[rows][dimension];
    for (int row = 0; row < rows; row++) {
      System.arraycopy(mean, 0, result[row], 0, dimension);
      for (int component = 0; component < components; component++) {
        for (int dim = 0; dim < dimension; dim++) {
          result[row][dim] += projections[row][component] * basis[component][dim];
        }
      }
    }
    return result;
  }

  private static Projection computeProjection(final double[][] data, final int components) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (data.length == 0) {
      return new Projection(0, 0, 0, new double[0], new double[0][0], new double[0][0]);
    }
    final int dimension = data[0].length;
    if (dimension == 0) throw new IllegalArgumentException("Dimension must be positive.");
    if (components < 0 || components > dimension) {
      throw new IllegalArgumentException(
          String.format("Components must be in range 0-%d: %d", dimension, components));
    }
    final int rows = data.length;
    final double[] mean = new double[dimension];
    for (final double[] row : data) {
      for (int dim = 0; dim < dimension; dim++) mean[dim] += row[dim];
    }
    for (int dim = 0; dim < dimension; dim++) mean[dim] /= rows;
    final double[][] covariance = new double[dimension][dimension];
    for (final double[] row : data) {
      for (int first = 0; first < dimension; first++) {
        final double centeredFirst = row[first] - mean[first];
        for (int second = first; second < dimension; second++) {
          covariance[first][second] += centeredFirst * (row[second] - mean[second]);
        }
      }
    }
    for (int first = 0; first < dimension; first++) {
      for (int second = first; second < dimension; second++) {
        covariance[first][second] /= rows;
        covariance[second][first] = covariance[first][second];
      }
    }
    final double[][] basis = new double[components][dimension];
    for (int component = 0; component < components; component++) {
      double[] vector = new double[dimension];
      vector[component % dimension] = 1.0;
      for (int iteration = 0; iteration < POWER_ITERATIONS; iteration++) {
        final double[] next = multiply(covariance, vector);
        final double norm = norm(next);
        if (norm < 1e-12) {
          vector = new double[dimension];
          break;
        }
        for (int dim = 0; dim < dimension; dim++) vector[dim] = next[dim] / norm;
      }
      final double eigenvalue = dot(vector, multiply(covariance, vector));
      basis[component] = vector;
      for (int first = 0; first < dimension; first++) {
        for (int second = 0; second < dimension; second++) {
          covariance[first][second] -= eigenvalue * vector[first] * vector[second];
        }
      }
    }
    final double[][] projections = new double[rows][components];
    for (int row = 0; row < rows; row++) {
      for (int component = 0; component < components; component++) {
        double projection = 0.0;
        for (int dim = 0; dim < dimension; dim++) {
          projection += (data[row][dim] - mean[dim]) * basis[component][dim];
        }
        projections[row][component] = projection;
      }
    }
    return new Projection(rows, dimension, components, mean, basis, projections);
  }

  private static double[] multiply(final double[][] matrix, final double[] vector) {
    final double[] result = new double[vector.length];
    for (int row = 0; row < vector.length; row++) {
      double sum = 0.0;
      for (int column = 0; column < vector.length; column++) {
        sum += matrix[row][column] * vector[column];
      }
      result[row] = sum;
    }
    return result;
  }

  private static double dot(final double[] first, final double[] second) {
    double sum = 0.0;
    for (int index = 0; index < first.length; index++) sum += first[index] * second[index];
    return sum;
  }

  private static double norm(final double[] values) {
    return Math.sqrt(dot(values, values));
  }
}

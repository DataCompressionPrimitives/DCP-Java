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

/** Fits a polynomial of a chosen degree to a signal using least squares. */
public final class PolynomialEquationQuantizer {

  private PolynomialEquationQuantizer() {}

  public static byte[] encode(final double[] values, final int degree) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (degree < 0 || degree > 8) {
      throw new IllegalArgumentException(String.format("Degree must be 0-8: %d", degree));
    }
    final int dimension = degree + 1;
    final double[][] matrix = new double[dimension][dimension + 1];
    for (int row = 0; row < dimension; row++) {
      for (int column = 0; column < dimension; column++) {
        double sum = 0.0;
        for (int index = 0; index < values.length; index++) {
          sum += Math.pow(index, row + column);
        }
        matrix[row][column] = sum;
      }
      double rhs = 0.0;
      for (int index = 0; index < values.length; index++) {
        rhs += values[index] * Math.pow(index, row);
      }
      matrix[row][dimension] = rhs;
    }
    final double[] coefficients = solve(matrix);
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, values.length);
    LossyCodecSupport.writeInt(out, degree);
    LossyCodecSupport.writeDoubles(out, coefficients);
    return out.toByteArray();
  }

  private static double[] solve(final double[][] augmented) {
    final int dimension = augmented.length;
    final double[][] matrix = new double[dimension][dimension + 1];
    for (int row = 0; row < dimension; row++) {
      matrix[row] = java.util.Arrays.copyOf(augmented[row], dimension + 1);
    }
    for (int column = 0; column < dimension; column++) {
      int pivot = column;
      for (int row = column + 1; row < dimension; row++) {
        if (Math.abs(matrix[row][column]) > Math.abs(matrix[pivot][column])) {
          pivot = row;
        }
      }
      if (Math.abs(matrix[pivot][column]) < 1e-12) {
        continue;
      }
      final double[] swap = matrix[column];
      matrix[column] = matrix[pivot];
      matrix[pivot] = swap;
      final double divisor = matrix[column][column];
      for (int entry = column; entry <= dimension; entry++) {
        matrix[column][entry] /= divisor;
      }
      for (int row = 0; row < dimension; row++) {
        if (row == column) continue;
        final double factor = matrix[row][column];
        if (factor == 0.0) continue;
        for (int entry = column; entry <= dimension; entry++) {
          matrix[row][entry] -= factor * matrix[column][entry];
        }
      }
    }
    final double[] solution = new double[dimension];
    for (int index = 0; index < dimension; index++) {
      solution[index] = matrix[index][dimension];
    }
    return solution;
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int count = LossyCodecSupport.readInt(in);
    final int degree = LossyCodecSupport.readInt(in);
    final double[] coefficients = LossyCodecSupport.readDoubles(in);
    if (count < 0 || degree < 0 || degree > 8 || coefficients.length != degree + 1) {
      throw new IllegalArgumentException("Invalid polynomial header.");
    }
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      double value = 0.0;
      double power = 1.0;
      for (final double coefficient : coefficients) {
        value += coefficient * power;
        power *= index;
      }
      result[index] = value;
    }
    return result;
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.signal;

/** Orthonormal DCT-II / inverse DCT-II transforms for one- and two-dimensional blocks. */
public final class DiscreteCosineTransform {

  private DiscreteCosineTransform() {}

  public static double[] forward(final double[] input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int size = input.length;
    final double[] output = new double[size];
    if (size == 0) return output;
    final double zeroScale = Math.sqrt(1.0 / size);
    final double scale = Math.sqrt(2.0 / size);
    for (int k = 0; k < size; k++) {
      double sum = 0.0;
      for (int n = 0; n < size; n++) {
        sum += input[n] * Math.cos((Math.PI * (n + 0.5) * k) / size);
      }
      output[k] = sum * (k == 0 ? zeroScale : scale);
    }
    return output;
  }

  public static double[] inverse(final double[] coefficients) {
    if (coefficients == null) throw new IllegalArgumentException("Coefficients must not be null.");
    final int size = coefficients.length;
    final double[] output = new double[size];
    if (size == 0) return output;
    final double zeroScale = Math.sqrt(1.0 / size);
    final double scale = Math.sqrt(2.0 / size);
    for (int n = 0; n < size; n++) {
      double sum = coefficients[0] * zeroScale;
      for (int k = 1; k < size; k++) {
        sum += coefficients[k] * scale * Math.cos((Math.PI * (n + 0.5) * k) / size);
      }
      output[n] = sum;
    }
    return output;
  }

  public static double[] forward2D(final double[] block, final int size) {
    validateBlock(block, size);
    final double[] temp = new double[block.length];
    final double[] row = new double[size];

    for (int y = 0; y < size; y++) {
      System.arraycopy(block, y * size, row, 0, size);
      final double[] transformedRow = forward(row);
      System.arraycopy(transformedRow, 0, temp, y * size, size);
    }
    final double[] result = new double[block.length];
    final double[] column = new double[size];

    for (int x = 0; x < size; x++) {
      for (int y = 0; y < size; y++) column[y] = temp[y * size + x];
      final double[] transformedColumn = forward(column);
      for (int y = 0; y < size; y++) result[y * size + x] = transformedColumn[y];
    }
    return result;
  }

  public static double[] inverse2D(final double[] coefficients, final int size) {
    validateBlock(coefficients, size);
    final double[] temp = new double[coefficients.length];
    final double[] row = new double[size];

    for (int y = 0; y < size; y++) {
      System.arraycopy(coefficients, y * size, row, 0, size);
      final double[] inverseRow = inverse(row);
      System.arraycopy(inverseRow, 0, temp, y * size, size);
    }
    final double[] result = new double[coefficients.length];
    final double[] column = new double[size];

    for (int x = 0; x < size; x++) {
      for (int y = 0; y < size; y++) column[y] = temp[y * size + x];
      final double[] inverseColumn = inverse(column);
      for (int y = 0; y < size; y++) result[y * size + x] = inverseColumn[y];
    }
    return result;
  }

  private static void validateBlock(final double[] block, final int size) {
    if (block == null || size < 1 || block.length != size * size) {
      throw new IllegalArgumentException("Invalid DCT block dimensions.");
    }
  }
}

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

import java.util.Arrays;
import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Projects points onto a selected subset of dimensions and serializes the sampled matrix. */
public final class DimensionalSampler {

  private DimensionalSampler() {}

  public static double[][] sample(final double[][] points, final int[] dimensions) {
    if (points == null || dimensions == null) {
      throw new IllegalArgumentException("Points and dimensions must not be null.");
    }
    final double[][] result = new double[points.length][dimensions.length];
    for (int row = 0; row < points.length; row++) {
      if (points[row] == null) throw new IllegalArgumentException("Point row is null.");
      for (int column = 0; column < dimensions.length; column++) {
        final int dimension = dimensions[column];
        if (dimension < 0 || dimension >= points[row].length) {
          throw new IllegalArgumentException(
              String.format("Dimension out of range: %d", dimension));
        }
        result[row][column] = points[row][dimension];
      }
    }
    return result;
  }

  public static byte[] encode(final double[][] points, final int[] dimensions) {
    final double[][] sampled = sample(points, dimensions);
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, sampled.length);
    LossyCodecSupport.writeInt(out, dimensions.length);
    for (final int dimension : dimensions) {
      LossyCodecSupport.writeInt(out, dimension);
    }
    for (final double[] row : sampled) {
      for (final double value : row) {
        LossyCodecSupport.writeDouble(out, value);
      }
    }
    return out.toByteArray();
  }

  public static double[][] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int rows = LossyCodecSupport.readInt(in);
    final int columns = LossyCodecSupport.readInt(in);
    if (rows < 0 || columns < 0) {
      throw new IllegalArgumentException("Invalid sampled matrix dimensions.");
    }
    for (int index = 0; index < columns; index++) {
      LossyCodecSupport.readInt(in);
    }
    final double[][] result = new double[rows][columns];
    for (int row = 0; row < rows; row++) {
      for (int column = 0; column < columns; column++) {
        result[row][column] = LossyCodecSupport.readDouble(in);
      }
    }
    return result;
  }

  public static int[] decodeDimensions(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    LossyCodecSupport.readInt(in);
    final int columns = LossyCodecSupport.readInt(in);
    final int[] dimensions = new int[columns];
    for (int index = 0; index < columns; index++) {
      dimensions[index] = LossyCodecSupport.readInt(in);
    }
    return dimensions;
  }

  public static double[] flatten(final double[][] values) {
    final int rows = values.length;
    final int columns = rows == 0 ? 0 : values[0].length;
    final double[] result = new double[rows * columns];
    for (int row = 0; row < rows; row++) {
      System.arraycopy(values[row], 0, result, row * columns, columns);
    }
    return Arrays.copyOf(result, result.length);
  }
}

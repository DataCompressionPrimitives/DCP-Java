/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.signal;

/** Orthonormal Walsh-Hadamard transform for power-of-two length signals. */
public final class HadamardTransform {

  private HadamardTransform() {}

  public static double[] forward(final double[] input) {
    return transform(input);
  }

  public static double[] inverse(final double[] input) {
    return transform(input);
  }

  private static double[] transform(final double[] input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int length = input.length;
    if (length == 0) return new double[0];
    if ((length & (length - 1)) != 0) {
      throw new IllegalArgumentException(
          String.format("Hadamard length must be a power of two: %d", length));
    }
    final double[] result = input.clone();
    for (int span = 1; span < length; span <<= 1) {
      for (int offset = 0; offset < length; offset += span << 1) {
        for (int index = 0; index < span; index++) {
          final double first = result[offset + index];
          final double second = result[offset + index + span];
          result[offset + index] = first + second;
          result[offset + index + span] = first - second;
        }
      }
    }
    final double normalization = Math.sqrt(1.0 / length);
    for (int index = 0; index < length; index++) {
      result[index] *= normalization;
    }
    return result;
  }
}

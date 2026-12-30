/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.entities.bit.ProgressiveHint;

/**
 * Matryoshka ordered-prefix vector quantization honoring {@link ProgressiveHint} quality layers.
 *
 * <p>Prefixes are quantized independently with {@link GroupWiseQuantizer} in INT4 format. The
 * number of emitted prefixes is limited to layers allowed by the hint; the logical unit count is
 * ignored for output shape but validated by {@link ProgressiveHint}.
 */
public final class MatryoshkaVectorQuantizer {

  private MatryoshkaVectorQuantizer() {}

  public static float[][] quantize(
      final float[] vector, final int[] prefixDimensions, final ProgressiveHint hint) {
    if (vector == null) throw new IllegalArgumentException("Vector must not be null.");
    if (prefixDimensions == null || prefixDimensions.length == 0) {
      throw new IllegalArgumentException("Prefix dimensions must not be null or empty.");
    }
    if (hint == null) throw new IllegalArgumentException("Progressive hint must not be null.");
    int previous = 0;
    int allowedLayers = 0;
    for (int layer = 0; layer < prefixDimensions.length; layer++) {
      final int dimension = prefixDimensions[layer];
      if (dimension <= previous || dimension > vector.length) {
        throw new IllegalArgumentException(
            String.format("Invalid prefix dimension at layer %d: %d", layer, dimension));
      }
      previous = dimension;
      if (hint.allowsQualityLayer(layer)) allowedLayers++;
    }
    final float[][] result = new float[allowedLayers][];
    for (int layer = 0; layer < allowedLayers; layer++) {
      final int dimension = prefixDimensions[layer];
      final float[] prefix = java.util.Arrays.copyOf(vector, dimension);
      final GroupWiseQuantizer.Quantized quantized =
          GroupWiseQuantizer.quantize(
              prefix, Math.min(dimension, 64), GroupWiseQuantizer.Format.INT4, 0);
      result[layer] = GroupWiseQuantizer.dequantize(quantized);
    }
    return result;
  }
}

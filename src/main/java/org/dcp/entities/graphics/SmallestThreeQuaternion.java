/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/**
 * Smallest-three quaternion packing: 2 bits for the largest component index plus three 10-bit
 * quantized components.
 *
 * <p>The quaternion is normalized and sign-canonicalized so its largest component is non-negative;
 * the omitted component is reconstructed from the unit-norm constraint. This is a compact rotation
 * representation, not an exact float storage format.
 */
public final class SmallestThreeQuaternion {

  public static final int COMPONENT_BITS = 10;
  private static final int COMPONENT_MASK = (1 << COMPONENT_BITS) - 1;
  private static final float COMPONENT_MAX = 1.0f / (float) Math.sqrt(2.0);

  private SmallestThreeQuaternion() {}

  public static int pack(final float x, final float y, final float z, final float w) {
    validateFinite(x, y, z, w);
    final double norm =
        Math.sqrt((double) x * x + (double) y * y + (double) z * z + (double) w * w);
    if (norm == 0.0) {
      throw new IllegalArgumentException("Quaternion must have non-zero norm.");
    }
    float[] components = {
      (float) (x / norm), (float) (y / norm), (float) (z / norm), (float) (w / norm)
    };
    int largest = 0;
    for (int index = 1; index < 4; index++) {
      if (Math.abs(components[index]) > Math.abs(components[largest])) largest = index;
    }
    if (components[largest] < 0.0f) {
      for (int index = 0; index < 4; index++) components[index] = -components[index];
    }
    int packed = largest & 3;
    int shift = 2;
    for (int index = 0; index < 4; index++) {
      if (index == largest) continue;
      final int quantized = quantize(components[index]);
      packed |= quantized << shift;
      shift += COMPONENT_BITS;
    }
    return packed;
  }

  public static float[] unpack(final int packed) {
    final int largest = packed & 3;
    final float[] components = new float[4];
    double sumSquares = 0.0;
    int position = 0;
    int shift = 2;
    for (int index = 0; index < 4; index++) {
      if (index == largest) continue;
      final int quantized = (packed >>> shift) & COMPONENT_MASK;
      final float value = dequantize(quantized);
      components[index] = value;
      sumSquares += (double) value * value;
      shift += COMPONENT_BITS;
      position++;
    }
    components[largest] = (float) Math.sqrt(Math.max(0.0, 1.0 - sumSquares));
    return components;
  }

  private static int quantize(final float value) {
    final float clamped = Math.max(-COMPONENT_MAX, Math.min(COMPONENT_MAX, value));
    final float normalized = (clamped + COMPONENT_MAX) / (2.0f * COMPONENT_MAX);
    return Math.max(0, Math.min(COMPONENT_MASK, Math.round(normalized * COMPONENT_MASK)));
  }

  private static float dequantize(final int value) {
    final float normalized = (float) value / (float) COMPONENT_MASK;
    return normalized * (2.0f * COMPONENT_MAX) - COMPONENT_MAX;
  }

  private static void validateFinite(final float x, final float y, final float z, final float w) {
    if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z) || !Float.isFinite(w)) {
      throw new IllegalArgumentException("Quaternion components must be finite.");
    }
  }
}

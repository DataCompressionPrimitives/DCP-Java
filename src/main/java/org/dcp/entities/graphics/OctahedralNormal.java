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
 * Octahedral unit-normal mapping with configurable per-component quantization.
 *
 * <p>A unit vector is mapped onto an octahedron, quantized in two coordinates and reconstructed by
 * folding the negative hemisphere back. Packed values use {@code 2 * bits} low bits.
 */
public final class OctahedralNormal {

  public static final int MINIMUM_BITS = 2;
  public static final int MAXIMUM_BITS = 15;
  public static final int DEFAULT_BITS = 10;

  private OctahedralNormal() {}

  public static int pack(final float x, final float y, final float z, final int bits) {
    validateBits(bits);
    if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
      throw new IllegalArgumentException("Normal components must be finite.");
    }
    final float length = Math.abs(x) + Math.abs(y) + Math.abs(z);
    if (length == 0.0f) {
      return packCoordinates(0.0f, 0.0f, bits);
    }
    float octX = x / length;
    float octY = y / length;
    if (z < 0.0f) {
      final float oldX = octX;
      octX = (1.0f - Math.abs(octY)) * sign(oldX);
      octY = (1.0f - Math.abs(oldX)) * sign(octY);
    }
    return packCoordinates(octX, octY, bits);
  }

  public static float[] unpack(final int packed, final int bits) {
    validateBits(bits);
    final int mask = (1 << bits) - 1;
    final int qx = packed & mask;
    final int qy = (packed >>> bits) & mask;
    float x = ((float) qx / (float) mask) * 2.0f - 1.0f;
    float y = ((float) qy / (float) mask) * 2.0f - 1.0f;
    final float z = 1.0f - Math.abs(x) - Math.abs(y);
    if (z < 0.0f) {
      final float oldX = x;
      x = (1.0f - Math.abs(y)) * sign(oldX);
      y = (1.0f - Math.abs(oldX)) * sign(y);
    }
    final float length = (float) Math.sqrt((double) x * x + (double) y * y + (double) z * z);
    if (length == 0.0f) return new float[] {0.0f, 0.0f, 1.0f};
    return new float[] {x / length, y / length, z / length};
  }

  private static int packCoordinates(final float octX, final float octY, final int bits) {
    final int mask = (1 << bits) - 1;
    final int qx = Math.max(0, Math.min(mask, Math.round((octX + 1.0f) * 0.5f * mask)));
    final int qy = Math.max(0, Math.min(mask, Math.round((octY + 1.0f) * 0.5f * mask)));
    return qx | (qy << bits);
  }

  private static void validateBits(final int bits) {
    if (bits < MINIMUM_BITS || bits > MAXIMUM_BITS) {
      throw new IllegalArgumentException(
          "Octahedral bits must be in range " + MINIMUM_BITS + "-" + MAXIMUM_BITS + ": " + bits);
    }
  }

  private static float sign(final float value) {
    return value >= 0.0f ? 1.0f : -1.0f;
  }
}

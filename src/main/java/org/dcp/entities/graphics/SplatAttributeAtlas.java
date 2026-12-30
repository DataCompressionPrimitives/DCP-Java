/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

import org.dcp.entities.signal.DiscreteWaveletTransform;

/**
 * Immutable 2D splat attribute atlas with per-channel wavelet forward/inverse transforms.
 *
 * <p>Planes are stored row-major with defensive copies. Flat planes of even length are transformed
 * with the reversible-ish CDF 5/3 float lifting; odd-length planes are copied unchanged.
 */
public final class SplatAttributeAtlas {

  private final int width;
  private final int height;
  private final int channels;
  private final float[][] planes;

  public SplatAttributeAtlas(
      final int width, final int height, final int channels, final float[][] planes) {
    if (width <= 0 || height <= 0) {
      throw new IllegalArgumentException("Atlas dimensions must be positive.");
    }
    if (channels <= 0) {
      throw new IllegalArgumentException("Atlas channel count must be positive.");
    }
    if (planes == null || planes.length != channels) {
      throw new IllegalArgumentException("Atlas plane count must match channels.");
    }
    final int pixels = width * height;
    this.width = width;
    this.height = height;
    this.channels = channels;
    this.planes = new float[channels][pixels];
    for (int channel = 0; channel < channels; channel++) {
      if (planes[channel] == null || planes[channel].length != pixels) {
        throw new IllegalArgumentException("Atlas plane has invalid length.");
      }
      System.arraycopy(planes[channel], 0, this.planes[channel], 0, pixels);
    }
  }

  public static SplatAttributeAtlas fromSplats(final GaussianSplatLod.Splat[] splats) {
    if (splats == null) throw new IllegalArgumentException("Splats must not be null.");
    int width = 1;
    while (width * width < Math.max(1, splats.length)) width <<= 1;
    final int height = Math.max(1, (splats.length + width - 1) / width);
    final float[][] planes = new float[10][width * height];
    for (int index = 0; index < splats.length; index++) {
      final GaussianSplatLod.Splat splat = splats[index];
      if (splat == null) throw new IllegalArgumentException("Splat must not be null.");
      final float[] position = splat.position();
      final float[] scale = splat.scale();
      final float[] harmonics = splat.sphericalHarmonics();
      for (int axis = 0; axis < 3; axis++) {
        planes[axis][index] = position[axis];
        planes[3 + axis][index] = scale[axis];
      }
      planes[6][index] = splat.opacity();
      for (int harmonic = 0; harmonic < Math.min(3, harmonics.length); harmonic++) {
        planes[7 + harmonic][index] = harmonics[harmonic];
      }
    }
    return new SplatAttributeAtlas(width, height, 10, planes);
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  public int channels() {
    return channels;
  }

  public float[] plane(final int channel) {
    if (channel < 0 || channel >= channels) {
      throw new IndexOutOfBoundsException("Atlas channel out of range: " + channel);
    }
    return planes[channel].clone();
  }

  public SplatAttributeAtlas waveletForward() {
    return transform(true);
  }

  public SplatAttributeAtlas waveletInverse() {
    return transform(false);
  }

  private SplatAttributeAtlas transform(final boolean forward) {
    final float[][] result = new float[channels][width * height];
    for (int channel = 0; channel < channels; channel++) {
      final float[] plane = planes[channel];
      if ((plane.length & 1) != 0) {
        result[channel] = plane.clone();
        continue;
      }
      final double[] input = new double[plane.length];
      for (int index = 0; index < plane.length; index++) input[index] = plane[index];
      final double[] transformed =
          forward
              ? DiscreteWaveletTransform.lift53Forward(input)
              : DiscreteWaveletTransform.lift53Inverse(input);
      for (int index = 0; index < plane.length; index++) {
        result[channel][index] = (float) transformed[index];
      }
    }
    return new SplatAttributeAtlas(width, height, channels, result);
  }
}

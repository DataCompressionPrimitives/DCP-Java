/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

/**
 * Group-wise tensor quantization with int4, int3 and normal-float (NF4) formats plus sparse outlier
 * escape lanes.
 *
 * <p>Each group stores a single scale and per-element codes. Up to {@code outlierCount} values with
 * the largest magnitudes are kept in escape lanes as exact floats, preserving outliers without
 * inflating the group scale. The result is immutable and stateless; no codec wire format is
 * implied.
 */
public final class GroupWiseQuantizer {

  /** Quantization grid. */
  public enum Format {
    /** Uniform signed 4-bit levels -7..7. */
    INT4,
    /** Uniform signed 3-bit levels -3..3. */
    INT3,
    /** 4-bit normal-float lookup levels in [-1, 1], scaled per group. */
    NF4
  }

  private static final float[] NF4_LEVELS = {
    -1.0f,
    -0.6961928009986877f,
    -0.5250730514526367f,
    -0.39491748809814453f,
    -0.28444138169288635f,
    -0.18477343022823334f,
    -0.09105003625154495f,
    0.0f,
    0.07958029955625534f,
    0.16093020141124725f,
    0.24611230194568634f,
    0.33791524171829224f,
    0.44070982933044434f,
    0.5626170039176941f,
    0.7229568362236023f,
    1.0f
  };

  private GroupWiseQuantizer() {}

  /** Immutable quantized representation. */
  public static final class Quantized {
    private final int valueCount;
    private final int groupSize;
    private final Format format;
    private final int outlierLimit;
    private final float[] scales;
    private final byte[] codes;
    private final int[] outlierCounts;
    private final int[] outlierIndices;
    private final float[] outlierValues;

    private Quantized(
        final int valueCount,
        final int groupSize,
        final Format format,
        final int outlierLimit,
        final float[] scales,
        final byte[] codes,
        final int[] outlierCounts,
        final int[] outlierIndices,
        final float[] outlierValues) {
      this.valueCount = valueCount;
      this.groupSize = groupSize;
      this.format = format;
      this.outlierLimit = outlierLimit;
      this.scales = scales.clone();
      this.codes = codes.clone();
      this.outlierCounts = outlierCounts.clone();
      this.outlierIndices = outlierIndices.clone();
      this.outlierValues = outlierValues.clone();
    }

    public int valueCount() {
      return valueCount;
    }

    public int groupSize() {
      return groupSize;
    }

    public Format format() {
      return format;
    }

    public int outlierLimit() {
      return outlierLimit;
    }

    public int groupCount() {
      return scales.length;
    }

    public float[] scales() {
      return scales.clone();
    }

    public byte[] codes() {
      return codes.clone();
    }

    public int[] outlierCounts() {
      return outlierCounts.clone();
    }

    public int[] outlierIndices() {
      return outlierIndices.clone();
    }

    public float[] outlierValues() {
      return outlierValues.clone();
    }
  }

  public static Quantized quantize(
      final float[] values, final int groupSize, final Format format, final int outlierLimit) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (format == null) throw new IllegalArgumentException("Format must not be null.");
    if (groupSize <= 0) {
      throw new IllegalArgumentException(
          String.format("Group size must be positive: %d", groupSize));
    }
    if (outlierLimit < 0) {
      throw new IllegalArgumentException(
          String.format("Outlier limit must be non-negative: %d", outlierLimit));
    }
    final int groupCount = values.length == 0 ? 0 : (values.length + groupSize - 1) / groupSize;
    final float[] scales = new float[groupCount];
    final byte[] codes = new byte[values.length];
    final int[] outlierCounts = new int[groupCount];
    final int[] outlierIndices = new int[values.length];
    final float[] outlierValues = new float[values.length];
    final int maximumQuantized = format == Format.INT3 ? 3 : 7;
    for (int group = 0; group < groupCount; group++) {
      final int start = group * groupSize;
      final int end = Math.min(values.length, start + groupSize);
      final int length = end - start;
      final boolean[] isOutlier = new boolean[length];
      int outlierPosition = 0;
      for (int selected = 0; selected < Math.min(outlierLimit, length); selected++) {
        int best = -1;
        float bestAbs = 0.0f;
        for (int index = 0; index < length; index++) {
          if (isOutlier[index]) continue;
          final float magnitude = Math.abs(values[start + index]);
          if (magnitude > bestAbs) {
            bestAbs = magnitude;
            best = index;
          }
        }
        if (best < 0 || bestAbs == 0.0f) break;
        isOutlier[best] = true;
        outlierIndices[start + outlierPosition] = start + best;
        outlierValues[start + outlierPosition] = values[start + best];
        outlierPosition++;
      }
      outlierCounts[group] = outlierPosition;
      float maximum = 0.0f;
      for (int index = 0; index < length; index++) {
        if (!isOutlier[index]) maximum = Math.max(maximum, Math.abs(values[start + index]));
      }
      if (format == Format.NF4) {
        scales[group] = maximum;
        for (int index = 0; index < length; index++) {
          if (isOutlier[index]) continue;
          final float normalized = maximum == 0.0f ? 0.0f : values[start + index] / maximum;
          codes[start + index] = (byte) nearestNF4Index(normalized);
        }
      } else {
        final float scale = maximum == 0.0f ? 0.0f : maximum / maximumQuantized;
        scales[group] = scale;
        for (int index = 0; index < length; index++) {
          if (isOutlier[index]) continue;
          final int quantized =
              scale == 0.0f
                  ? 0
                  : Math.max(
                      -maximumQuantized,
                      Math.min(maximumQuantized, Math.round(values[start + index] / scale)));
          codes[start + index] = (byte) quantized;
        }
      }
    }
    return new Quantized(
        values.length,
        groupSize,
        format,
        outlierLimit,
        scales,
        codes,
        outlierCounts,
        outlierIndices,
        outlierValues);
  }

  public static float[] dequantize(final Quantized quantized) {
    if (quantized == null) throw new IllegalArgumentException("Quantized values must not be null.");
    final float[] result = new float[quantized.valueCount];
    for (int group = 0; group < quantized.groupCount(); group++) {
      final int start = group * quantized.groupSize;
      final int end = Math.min(quantized.valueCount, start + quantized.groupSize);
      final float scale = quantized.scales[group];
      for (int index = start; index < end; index++) {
        if (quantized.format == Format.NF4) {
          result[index] = NF4_LEVELS[quantized.codes[index] & 0xFF] * scale;
        } else {
          result[index] = quantized.codes[index] * scale;
        }
      }
      for (int entry = 0; entry < quantized.outlierCounts[group]; entry++) {
        final int flat = start + entry;
        result[quantized.outlierIndices[flat]] = quantized.outlierValues[flat];
      }
    }
    return result;
  }

  private static int nearestNF4Index(final float value) {
    int best = 0;
    float bestDistance = Float.MAX_VALUE;
    for (int index = 0; index < NF4_LEVELS.length; index++) {
      final float distance = Math.abs(value - NF4_LEVELS[index]);
      if (distance < bestDistance) {
        bestDistance = distance;
        best = index;
      }
    }
    return best;
  }
}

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
 * Sequence-axis KV-cache delta coding with per-channel int4 quantization and sparse outlier escape
 * lanes.
 *
 * <p>Each channel owns a scale derived from its non-outlier deltas. Up to {@code outlierLimit}
 * largest-magnitude deltas per sequence position are kept exactly in escape lanes; the remaining
 * deltas are quantized to signed 4-bit levels. Results are immutable and do not imply a wire
 * format.
 */
public final class KvCacheDeltaCodec {

  private static final int MAXIMUM_QUANTIZED = 7;

  /** Immutable cache configuration. */
  public static final class Hint {
    private final int channels;
    private final int outlierLimit;

    public Hint(final int channels, final int outlierLimit) {
      if (channels <= 0) {
        throw new IllegalArgumentException(
            String.format("Channels must be positive: %d", channels));
      }
      if (outlierLimit < 0) {
        throw new IllegalArgumentException(
            String.format("Outlier limit must be non-negative: %d", outlierLimit));
      }
      this.channels = channels;
      this.outlierLimit = outlierLimit;
    }

    public int channels() {
      return channels;
    }

    public int outlierLimit() {
      return outlierLimit;
    }
  }

  /** Immutable delta-coded cache result. */
  public static final class Result {
    private final int sequenceLength;
    private final int channels;
    private final int outlierLimit;
    private final float[] channelScales;
    private final byte[] codes;
    private final int[] outlierCounts;
    private final int[] outlierIndices;
    private final float[] outlierValues;

    private Result(
        final int sequenceLength,
        final int channels,
        final int outlierLimit,
        final float[] channelScales,
        final byte[] codes,
        final int[] outlierCounts,
        final int[] outlierIndices,
        final float[] outlierValues) {
      this.sequenceLength = sequenceLength;
      this.channels = channels;
      this.outlierLimit = outlierLimit;
      this.channelScales = channelScales.clone();
      this.codes = codes.clone();
      this.outlierCounts = outlierCounts.clone();
      this.outlierIndices = outlierIndices.clone();
      this.outlierValues = outlierValues.clone();
    }

    public int sequenceLength() {
      return sequenceLength;
    }

    public int channels() {
      return channels;
    }

    public int outlierLimit() {
      return outlierLimit;
    }

    public float[] channelScales() {
      return channelScales.clone();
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

  private KvCacheDeltaCodec() {}

  public static Result encode(final float[] values, final Hint hint) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (hint == null) throw new IllegalArgumentException("Hint must not be null.");
    final int channels = hint.channels();
    if (values.length % channels != 0) {
      throw new IllegalArgumentException("Value count must be a multiple of channels.");
    }
    final int sequenceLength = values.length / channels;
    final int outlierLimit = hint.outlierLimit();
    final float[] deltas = new float[values.length];
    for (int token = 0; token < sequenceLength; token++) {
      for (int channel = 0; channel < channels; channel++) {
        final int index = token * channels + channel;
        final float previous = token == 0 ? 0.0f : values[index - channels];
        deltas[index] = values[index] - previous;
      }
    }
    final int[] outlierCounts = new int[sequenceLength];
    final int outlierSlots = sequenceLength * outlierLimit;
    final int[] outlierIndices = new int[outlierSlots];
    final float[] outlierValues = new float[outlierSlots];
    final boolean[] isOutlier = new boolean[values.length];
    for (int token = 0; token < sequenceLength; token++) {
      final int base = token * channels;
      int found = 0;
      for (int selected = 0; selected < Math.min(outlierLimit, channels); selected++) {
        int best = -1;
        float bestAbs = 0.0f;
        for (int channel = 0; channel < channels; channel++) {
          final int index = base + channel;
          if (isOutlier[index]) continue;
          final float magnitude = Math.abs(deltas[index]);
          if (magnitude > bestAbs) {
            bestAbs = magnitude;
            best = index;
          }
        }
        if (best < 0 || bestAbs == 0.0f) break;
        isOutlier[best] = true;
        final int slot = token * outlierLimit + found;
        outlierIndices[slot] = best;
        outlierValues[slot] = values[best];
        found++;
      }
      outlierCounts[token] = found;
    }
    final float[] scales = new float[channels];
    for (int channel = 0; channel < channels; channel++) {
      float maximum = 0.0f;
      for (int token = 0; token < sequenceLength; token++) {
        final int index = token * channels + channel;
        if (!isOutlier[index]) maximum = Math.max(maximum, Math.abs(deltas[index]));
      }
      scales[channel] = maximum / MAXIMUM_QUANTIZED;
    }
    final byte[] codes = new byte[values.length];
    for (int token = 0; token < sequenceLength; token++) {
      for (int channel = 0; channel < channels; channel++) {
        final int index = token * channels + channel;
        if (isOutlier[index]) continue;
        final float scale = scales[channel];
        if (scale == 0.0f) continue;
        final int quantized =
            Math.max(
                -MAXIMUM_QUANTIZED, Math.min(MAXIMUM_QUANTIZED, Math.round(deltas[index] / scale)));
        codes[index] = (byte) quantized;
      }
    }
    return new Result(
        sequenceLength,
        channels,
        outlierLimit,
        scales,
        codes,
        outlierCounts,
        outlierIndices,
        outlierValues);
  }

  public static float[] decode(final Result result) {
    if (result == null) throw new IllegalArgumentException("Result must not be null.");
    final int channels = result.channels();
    final float[] restored = new float[result.sequenceLength() * channels];
    for (int token = 0; token < result.sequenceLength(); token++) {
      for (int channel = 0; channel < channels; channel++) {
        final int index = token * channels + channel;
        final float delta = result.codes[index] * result.channelScales[channel];
        restored[index] = (token == 0 ? 0.0f : restored[index - channels]) + delta;
      }
      for (int entry = 0; entry < result.outlierCounts[token]; entry++) {
        final int slot = token * result.outlierLimit + entry;
        final int index = result.outlierIndices[slot];
        final float previous = token == 0 ? 0.0f : restored[index - channels];
        restored[index] = result.outlierValues[slot];
      }
    }
    return restored;
  }
}

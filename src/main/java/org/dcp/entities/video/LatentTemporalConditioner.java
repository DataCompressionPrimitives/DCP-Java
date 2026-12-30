/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.video;

/**
 * Deterministic integer temporal latent conditioning at 1/8 frame rate and blended intra/inter
 * refresh block selection.
 */
public final class LatentTemporalConditioner {

  private static final int TEMPORAL_SCALE = 8;

  private LatentTemporalConditioner() {}

  /** Downsamples 8-frame groups to 1/8-rate latents using integer arithmetic. */
  public static int[] downsample8(final short[] frames, final int frameLength) {
    if (frames == null || frameLength <= 0) {
      throw new IllegalArgumentException("Frames and frame length must be valid.");
    }
    if (frames.length % (frameLength * TEMPORAL_SCALE) != 0) {
      throw new IllegalArgumentException("Frame count must be a multiple of eight.");
    }
    final int outputFrames = frames.length / (frameLength * TEMPORAL_SCALE);
    final int[] latent = new int[outputFrames * frameLength];
    for (int frame = 0; frame < outputFrames; frame++) {
      for (int pixel = 0; pixel < frameLength; pixel++) {
        long sum = 0L;
        for (int sample = 0; sample < TEMPORAL_SCALE; sample++) {
          sum += frames[(frame * TEMPORAL_SCALE + sample) * frameLength + pixel];
        }
        latent[frame * frameLength + pixel] = (int) Math.round((double) sum / TEMPORAL_SCALE);
      }
    }
    return latent;
  }

  /** Repeats each latent frame eight times for deterministic 1/8-scale expansion. */
  public static short[] upsample8(
      final int[] latent, final int outputFrameCount, final int frameLength) {
    if (latent == null
        || outputFrameCount < 0
        || frameLength <= 0
        || latent.length % frameLength != 0) {
      throw new IllegalArgumentException("Invalid latent expansion arguments.");
    }
    final int latentFrames = latent.length / frameLength;
    if (latentFrames == 0 && outputFrameCount > 0) {
      throw new IllegalArgumentException("Empty latent cannot expand to frames.");
    }
    final short[] frames = new short[outputFrameCount * frameLength];
    for (int frame = 0; frame < outputFrameCount; frame++) {
      final int latentFrame = Math.min(latentFrames - 1, frame / TEMPORAL_SCALE);
      for (int pixel = 0; pixel < frameLength; pixel++) {
        final int value = latent[latentFrame * frameLength + pixel];
        frames[frame * frameLength + pixel] =
            (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
      }
    }
    return frames;
  }

  /** Selects intra samples for refreshed blocks and inter samples otherwise. */
  public static short[] blendRefresh(
      final short[] inter,
      final short[] intra,
      final int blockSize,
      final boolean[] refreshedBlocks) {
    if (inter == null || intra == null || refreshedBlocks == null) {
      throw new IllegalArgumentException("Refresh inputs must not be null.");
    }
    if (inter.length != intra.length
        || blockSize <= 0
        || inter.length % blockSize != 0
        || refreshedBlocks.length != inter.length / blockSize) {
      throw new IllegalArgumentException("Invalid refresh block dimensions.");
    }
    final short[] result = new short[inter.length];
    for (int block = 0; block < refreshedBlocks.length; block++) {
      final int start = block * blockSize;
      final short[] source = refreshedBlocks[block] ? intra : inter;
      System.arraycopy(source, start, result, start, blockSize);
    }
    return result;
  }
}

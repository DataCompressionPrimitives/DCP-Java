/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.video.FilmGrainSideChannel;
import org.dcp.entities.video.LatentTemporalConditioner;
import org.dcp.examples.ExampleMetrics;

/**
 * Next-generation video example using MP4-style B/P GOPs, VVC-style intra coding, 1/8-rate temporal
 * latent conditioning, blended refresh blocks and film-grain side-channel parameters.
 */
public final class NextGenVideoExample {

  private static final int FRAME_WIDTH = 32;
  private static final int FRAME_HEIGHT = 32;
  private static final int FRAME_SIZE = FRAME_WIDTH * FRAME_HEIGHT;

  public static final class Result {
    public final int frameCount;
    public final int mp4Bytes;
    public final boolean mp4Exact;
    public final int latentValues;
    public final int latentMaxError;
    public final int grainSamples;
    public final double vvcPsnr;

    Result(
        final int frameCount,
        final int mp4Bytes,
        final boolean mp4Exact,
        final int latentValues,
        final int latentMaxError,
        final int grainSamples,
        final double vvcPsnr) {
      this.frameCount = frameCount;
      this.mp4Bytes = mp4Bytes;
      this.mp4Exact = mp4Exact;
      this.latentValues = latentValues;
      this.latentMaxError = latentMaxError;
      this.grainSamples = grainSamples;
      this.vvcPsnr = vvcPsnr;
    }
  }

  private NextGenVideoExample() {}

  public static Result run() {
    final List<byte[]> frames = new ArrayList<>();
    for (int frame = 0; frame < 8; frame++) {
      frames.add(Mp4BpFrameExample.sampleFrame(frame));
    }
    final byte[] mp4Encoded = Mp4BpFrameExample.encode(frames);
    final List<byte[]> mp4Decoded = Mp4BpFrameExample.decode(mp4Encoded);
    boolean exact = mp4Decoded.size() == frames.size();
    for (int index = 0; exact && index < frames.size(); index++) {
      exact = java.util.Arrays.equals(frames.get(index), mp4Decoded.get(index));
    }
    final short[] temporalFrames = new short[frames.size() * FRAME_SIZE];
    for (int frame = 0; frame < frames.size(); frame++) {
      for (int pixel = 0; pixel < FRAME_SIZE; pixel++) {
        temporalFrames[frame * FRAME_SIZE + pixel] = (short) (frames.get(frame)[pixel] & 0xFF);
      }
    }
    final int[] latent = LatentTemporalConditioner.downsample8(temporalFrames, FRAME_SIZE);
    final short[] expanded = LatentTemporalConditioner.upsample8(latent, frames.size(), FRAME_SIZE);
    int maxError = 0;
    for (int index = 0; index < temporalFrames.length; index++) {
      maxError = Math.max(maxError, Math.abs(temporalFrames[index] - expanded[index]));
    }
    final short[] inter = new short[FRAME_SIZE];
    final short[] intra = new short[FRAME_SIZE];
    for (int pixel = 0; pixel < FRAME_SIZE; pixel++) {
      inter[pixel] = temporalFrames[pixel];
      intra[pixel] = temporalFrames[FRAME_SIZE + pixel];
    }
    final boolean[] refreshedBlocks = new boolean[FRAME_SIZE / 4];
    for (int block = 0; block < refreshedBlocks.length; block++) {
      refreshedBlocks[block] = block % 3 == 0;
    }
    LatentTemporalConditioner.blendRefresh(inter, intra, 4, refreshedBlocks);
    final int[] grain = new FilmGrainSideChannel(32, 96, 0x5EEDL).generate(FRAME_SIZE);
    final int[] pixels = new int[FRAME_SIZE];
    for (int index = 0; index < FRAME_SIZE; index++) {
      pixels[index] = frames.get(0)[index] & 0xFF;
    }
    final byte[] vvcEncoded = VvcFrameCodec.encode(FRAME_WIDTH, FRAME_HEIGHT, pixels, 8.0);
    final int[] vvcDecoded = VvcFrameCodec.decode(vvcEncoded);
    return new Result(
        frames.size(),
        mp4Encoded.length,
        exact,
        latent.length,
        maxError,
        grain.length,
        ExampleMetrics.psnr(pixels, vvcDecoded));
  }

  public static void main(final String[] args) {
    final Result result = run();
    System.out.printf(
        "Next-gen video: frames=%d MP4=%d bytes exact=%s latent=%d maxErr=%d grain=%d VVC-PSNR=%.2f dB%n",
        result.frameCount,
        result.mp4Bytes,
        result.mp4Exact,
        result.latentValues,
        result.latentMaxError,
        result.grainSamples,
        result.vvcPsnr);
  }
}

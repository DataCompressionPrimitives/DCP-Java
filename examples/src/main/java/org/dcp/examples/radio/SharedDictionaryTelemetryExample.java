/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.radio;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.DcbCodec;
import org.dcp.entities.codes.DczCodec;
import org.dcp.entities.codes.SharedDictionaryHint;
import org.dcp.examples.ExampleStreams;

/**
 * Incremental telemetry frames under RFC 9842 shared-dictionary framing.
 *
 * <p>A telemetry baseline is carried once as the shared dictionary. Each later frame is reduced to
 * a sparse signed residual against that baseline and sent through {@code dcb} (Brotli) or {@code
 * dcz} (Zstandard) with the same {@link SharedDictionaryHint}; decoding adds the baseline back to
 * recover every frame exactly.
 */
public final class SharedDictionaryTelemetryExample {

  private static final int FRAME_SIZE = 4096;
  private static final int FRAME_COUNT = 4;
  private static final int UPDATE_WIDTH = 24;

  public static final class Result {
    public final int dictionaryBytes;
    public final int frameCount;
    public final int rawFrameBytes;
    public final int encodedFrameBytes;
    public final int fullFrameEncodedBytes;
    public final int wireBytes;
    public final boolean roundTrip;

    Result(
        final int dictionaryBytes,
        final int frameCount,
        final int rawFrameBytes,
        final int encodedFrameBytes,
        final int fullFrameEncodedBytes,
        final int wireBytes,
        final boolean roundTrip) {
      this.dictionaryBytes = dictionaryBytes;
      this.frameCount = frameCount;
      this.rawFrameBytes = rawFrameBytes;
      this.encodedFrameBytes = encodedFrameBytes;
      this.fullFrameEncodedBytes = fullFrameEncodedBytes;
      this.wireBytes = wireBytes;
      this.roundTrip = roundTrip;
    }
  }

  private SharedDictionaryTelemetryExample() {}

  public static Result run() {
    final byte[] dictionary = new byte[FRAME_SIZE];
    for (int index = 0; index < dictionary.length; index++) {
      dictionary[index] = (byte) (40 + ((index % 16) * 3));
    }
    final byte[][] frames = new byte[FRAME_COUNT][FRAME_SIZE];
    final byte[][] residuals = new byte[FRAME_COUNT][FRAME_SIZE];
    final int updateStart = FRAME_SIZE - UPDATE_WIDTH;
    for (int frame = 0; frame < FRAME_COUNT; frame++) {
      frames[frame] = dictionary.clone();
      final int start = (frame * 53) % (updateStart + 1);
      for (int offset = 0; offset < UPDATE_WIDTH; offset++) {
        final int index = start + offset;
        final int delta = ((index * 3 + frame) % 7) - 3;
        frames[frame][index] = (byte) (dictionary[index] + delta);
        residuals[frame][index] = (byte) delta;
      }
    }
    int encodedBytes = 0;
    int fullFrameEncodedBytes = 0;
    boolean roundTrip = true;
    final SharedDictionaryHint hint = new SharedDictionaryHint(dictionary, FRAME_SIZE);
    for (int frame = 0; frame < FRAME_COUNT; frame++) {
      final BitStreamCodec<SharedDictionaryHint> codec =
          (frame & 1) == 0 ? new DczCodec() : new DcbCodec();
      final byte[] encoded = ExampleStreams.encode(codec, hint, residuals[frame]);
      encodedBytes += encoded.length;
      final byte[] fullEncoded = ExampleStreams.encode(codec, hint, frames[frame]);
      fullFrameEncodedBytes += fullEncoded.length;
      final byte[] decodedResidual = ExampleStreams.decode(codec, hint, encoded);
      final byte[] reconstructed = new byte[FRAME_SIZE];
      for (int index = 0; index < FRAME_SIZE; index++) {
        reconstructed[index] = (byte) (dictionary[index] + decodedResidual[index]);
      }
      roundTrip = roundTrip && java.util.Arrays.equals(frames[frame], reconstructed);
    }
    final int rawFrameBytes = FRAME_COUNT * FRAME_SIZE;
    return new Result(
        dictionary.length,
        FRAME_COUNT,
        rawFrameBytes,
        encodedBytes,
        fullFrameEncodedBytes,
        dictionary.length + encodedBytes,
        roundTrip);
  }

  public static void main(final String[] args) {
    final Result result = run();
    System.out.printf(
        "Shared-dictionary telemetry: dictionary=%d bytes frames=%d raw=%d residualFrames=%d fullFrames=%d wire=%d exact=%s%n",
        result.dictionaryBytes,
        result.frameCount,
        result.rawFrameBytes,
        result.encodedFrameBytes,
        result.fullFrameEncodedBytes,
        result.wireBytes,
        result.roundTrip);
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.radio;

import org.dcp.entities.audio.FactorizedRvq;
import org.dcp.entities.audio.SemanticAudioRvq;
import org.dcp.entities.audio.SinusoidalVocoder;
import org.dcp.entities.bit.ProgressiveHint;
import org.dcp.entities.radio.AprsBase91;
import org.dcp.entities.radio.Ft8CrcFrame;
import org.dcp.entities.radio.Ft8Ldpc;
import org.dcp.entities.radio.XorFountainCodec;
import org.dcp.entities.signal.DiscreteCosineTransform;
import org.dcp.examples.ExampleMetrics;
import org.dcp.examples.audio.Mp3AudioExample;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Audio/radio showcase: factorized and semantic-first multi-scale RVQ, sinusoidal vocoder frames,
 * APRS Base-91 telemetry, FT8 CRC + LDPC(174,91) codewords and systematic LT fountain coding.
 */
public final class NextGenRadioAudioExample {

  public static final class Result {
    public final int rvqStages;
    public final double rvqRelativeError;
    public final int semanticScales;
    public final double semanticRelativeError;
    public final boolean semanticFrameRoundTrip;
    public final double[] semanticLayerErrors;
    public final int semanticPrefixUnreadBytes;
    public final int vocoderSinusoids;
    public final double vocoderSnr;
    public final double vocoderCodedSnr;
    public final String aprsTelemetry;
    public final long aprsDecoded;
    public final boolean ft8Valid;
    public final boolean ft8CorruptRejected;
    public final boolean ldpcValid;
    public final boolean ldpcCorruptRejected;
    public final int fountainBlocks;
    public final boolean fountainLtDecoded;

    Result(
        final int rvqStages,
        final double rvqRelativeError,
        final int semanticScales,
        final double semanticRelativeError,
        final boolean semanticFrameRoundTrip,
        final double[] semanticLayerErrors,
        final int semanticPrefixUnreadBytes,
        final int vocoderSinusoids,
        final double vocoderSnr,
        final double vocoderCodedSnr,
        final String aprsTelemetry,
        final long aprsDecoded,
        final boolean ft8Valid,
        final boolean ft8CorruptRejected,
        final boolean ldpcValid,
        final boolean ldpcCorruptRejected,
        final int fountainBlocks,
        final boolean fountainLtDecoded) {
      this.rvqStages = rvqStages;
      this.rvqRelativeError = rvqRelativeError;
      this.semanticScales = semanticScales;
      this.semanticRelativeError = semanticRelativeError;
      this.semanticFrameRoundTrip = semanticFrameRoundTrip;
      this.semanticLayerErrors = semanticLayerErrors.clone();
      this.semanticPrefixUnreadBytes = semanticPrefixUnreadBytes;
      this.vocoderSinusoids = vocoderSinusoids;
      this.vocoderSnr = vocoderSnr;
      this.vocoderCodedSnr = vocoderCodedSnr;
      this.aprsTelemetry = aprsTelemetry;
      this.aprsDecoded = aprsDecoded;
      this.ft8Valid = ft8Valid;
      this.ft8CorruptRejected = ft8CorruptRejected;
      this.ldpcValid = ldpcValid;
      this.ldpcCorruptRejected = ldpcCorruptRejected;
      this.fountainBlocks = fountainBlocks;
      this.fountainLtDecoded = fountainLtDecoded;
    }
  }

  private NextGenRadioAudioExample() {}

  public static Result run() {
    final short[] samples = Mp3AudioExample.sampleAudio(8000, 576);
    final double[] frame = new double[samples.length];
    for (int index = 0; index < samples.length; index++) {
      frame[index] = samples[index] / 32768.0;
    }
    final double[] spectrum = DiscreteCosineTransform.forward(frame);
    final float[] vector = new float[2];
    for (int index = 0; index < vector.length; index++) {
      vector[index] = (float) spectrum[index];
    }
    final float[] normalized = FactorizedRvq.normalize(vector);
    final float[][] stage = new float[8][2];
    for (int direction = 0; direction < stage.length; direction++) {
      final double angle = direction * Math.PI / 4.0;
      stage[direction] = new float[] {(float) Math.cos(angle), (float) Math.sin(angle)};
    }
    final float[][][] codebooks = new float[][][] {stage, stage, stage, stage};
    final FactorizedRvq.Result rvq = FactorizedRvq.quantize(normalized, codebooks);
    final float[] reconstructed = FactorizedRvq.reconstruct(rvq.indices(), codebooks);
    final double rvqError = ExampleMetrics.relativeError(normalized, reconstructed);
    final float[][] coarseSemantic = {{1.0f, 0.0f}, {0.0f, 1.0f}};
    final float[] semanticVector = {normalized[0] * 2.0f, normalized[1] * 2.0f};
    final float[][][][] semanticScales = new float[][][][] {{stage}, {stage}};
    final SemanticAudioRvq.Frame semanticFrame =
        SemanticAudioRvq.quantizeFrame(semanticVector, coarseSemantic, semanticScales);
    final float[] semanticReconstructed =
        SemanticAudioRvq.reconstruct(semanticFrame, coarseSemantic, semanticScales);
    final boolean semanticRoundTrip;
    final byte[] semanticFrameBytes;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SemanticAudioRvq.writeFrame(output, semanticFrame);
      semanticFrameBytes = output.toByteArray();
      final SemanticAudioRvq.Frame decoded =
          SemanticAudioRvq.readFrame(new ByteArrayBitInputStream(semanticFrameBytes));
      final float[] decodedReconstruction =
          SemanticAudioRvq.reconstruct(decoded, coarseSemantic, semanticScales);
      semanticRoundTrip = java.util.Arrays.equals(semanticReconstructed, decodedReconstruction);
    }
    final double[] semanticLayerErrors = new double[semanticScales.length + 1];
    int semanticPrefixUnreadBytes = 0;
    for (int layer = 0; layer <= semanticScales.length; layer++) {
      final ProgressiveHint hint = new ProgressiveHint(2, null, layer);
      final ByteArrayBitInputStream prefixInput = new ByteArrayBitInputStream(semanticFrameBytes);
      final SemanticAudioRvq.Frame prefix = SemanticAudioRvq.readFrame(prefixInput, hint);
      semanticLayerErrors[layer] =
          ExampleMetrics.relativeError(
              semanticVector,
              SemanticAudioRvq.reconstruct(prefix, coarseSemantic, semanticScales, hint));
      if (layer == 1) semanticPrefixUnreadBytes = prefixInput.available();
    }
    final short[] vocoderInput = Mp3AudioExample.sampleAudio(8000, 256);
    final SinusoidalVocoder.Frame vocoderFrame = SinusoidalVocoder.analyze(vocoderInput, 8000, 3);
    final short[] vocoderSynthesized = SinusoidalVocoder.synthesize(vocoderFrame);
    final double vocoderSnr = ExampleMetrics.snr(vocoderInput, vocoderSynthesized);
    final short[] codedSynthesized;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      SinusoidalVocoder.encodeTo(output, vocoderFrame);
      final SinusoidalVocoder.Frame decoded =
          SinusoidalVocoder.decodeFrom(new ByteArrayBitInputStream(output.toByteArray()));
      codedSynthesized = SinusoidalVocoder.synthesize(decoded);
    }
    final double vocoderCodedSnr = ExampleMetrics.snr(vocoderInput, codedSynthesized);
    final String telemetry = AprsBase91.encode(39123456L, 4);
    final boolean[] payload = new boolean[Ft8CrcFrame.PAYLOAD_BITS];
    final byte[] message = "CQ K1ABC".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    for (int bit = 0; bit < Ft8CrcFrame.PAYLOAD_BITS; bit++) {
      final int byteIndex = (bit / 8) % message.length;
      payload[bit] = ((message[byteIndex] >>> (7 - (bit % 8))) & 1) != 0;
    }
    final boolean[] framed = Ft8CrcFrame.appendCrc(payload);
    final boolean valid = Ft8CrcFrame.verify(framed);
    final boolean[] codeword = Ft8Ldpc.encode(framed);
    final boolean ldpcValid = Ft8Ldpc.verify(codeword);
    final boolean[] corruptedCodeword = codeword.clone();
    corruptedCodeword[173] = !corruptedCodeword[173];
    final boolean ldpcCorruptRejected = !Ft8Ldpc.verify(corruptedCodeword);
    framed[0] = !framed[0];
    final boolean corruptRejected = !Ft8CrcFrame.verify(framed);
    final byte[] fountainData = new byte[600];
    for (int index = 0; index < fountainData.length; index++) {
      fountainData[index] = (byte) ((index * 31 + 7) & 0xFF);
    }
    final int blockSize = 64;
    final int blockCount = (fountainData.length + blockSize - 1) / blockSize;
    final XorFountainCodec.Symbol[] symbols =
        XorFountainCodec.encode(fountainData, blockSize, blockCount * 5, 12345L);
    final XorFountainCodec.Decoder fountainDecoder =
        new XorFountainCodec.Decoder(blockCount, blockSize);
    for (int index = blockCount; index < symbols.length; index++) {
      fountainDecoder.addSymbol(symbols[index]);
    }
    final boolean fountainLtDecoded =
        fountainDecoder.isComplete()
            && java.util.Arrays.equals(fountainData, fountainDecoder.decode(fountainData.length));
    return new Result(
        codebooks.length,
        rvqError,
        semanticScales.length,
        ExampleMetrics.relativeError(semanticVector, semanticReconstructed),
        semanticRoundTrip,
        semanticLayerErrors,
        semanticPrefixUnreadBytes,
        vocoderFrame.sinusoids().length,
        vocoderSnr,
        vocoderCodedSnr,
        telemetry,
        AprsBase91.decode(telemetry),
        valid,
        corruptRejected,
        ldpcValid,
        ldpcCorruptRejected,
        blockCount,
        fountainLtDecoded);
  }

  public static void main(final String[] args) {
    final Result result = run();
    System.out.printf(
        "Audio/radio: RVQ stages=%d err=%.3f semanticScales=%d semanticErr=%.3f "
            + "layers=%s unread=%d vocoder=%d SNR=%.1f/%.1f dB APRS=%s(%d) FT8=%s "
            + "LDPC=%s fountain=%d/%s%n",
        result.rvqStages,
        result.rvqRelativeError,
        result.semanticScales,
        result.semanticRelativeError,
        java.util.Arrays.toString(result.semanticLayerErrors),
        result.semanticPrefixUnreadBytes,
        result.vocoderSinusoids,
        result.vocoderSnr,
        result.vocoderCodedSnr,
        result.aprsTelemetry,
        result.aprsDecoded,
        result.ft8Valid && result.ft8CorruptRejected,
        result.ldpcValid && result.ldpcCorruptRejected,
        result.fountainBlocks,
        result.fountainLtDecoded);
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.audio;

import org.dcp.entities.Constants;
import org.dcp.entities.bit.ProgressiveHint;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Semantic-first multi-scale audio RVQ frame coding.
 *
 * <p>A frame first selects one coarse semantic codebook token. Each subsequent scale refines the
 * remaining residual with a {@link FactorizedRvq} stage group, so prefixes of the scale tokens give
 * coarse-to-fine reconstructions. Frames serialize as a semantic token followed by one token list
 * per scale, with {@link FactorizedRvq#SKIP} stored as {@code 0xFFFF}.
 *
 * <p>Progressive-hint overloads treat quality layer 0 as the semantic token and quality layer
 * {@code k} ({@code 1..scaleCount}) as adding scale {@code k - 1}. The hint quality-layer cutoff is
 * applied to reconstruction, frame writing and prefix frame reading; the hint's logical-unit count
 * and bit limit are validated by {@link ProgressiveHint} but are not interpreted by this frame
 * helper.
 */
public final class SemanticAudioRvq {

  private static final int DIMENSION_BITS = Constants.BITS_IN_A_SHORT;
  private static final int TOKEN_BITS = Constants.BITS_IN_A_SHORT;
  private static final int COUNT_BITS = Constants.BITS_IN_A_BYTE;
  private static final int MAXIMUM_DIMENSION = (1 << DIMENSION_BITS) - 1;
  private static final int MAXIMUM_COUNT = (1 << COUNT_BITS) - 1;
  public static final int SKIP_TOKEN = MAXIMUM_DIMENSION;
  private static final int MAXIMUM_INDEX = SKIP_TOKEN - 1;

  public static final class Frame {
    private final int dimension;
    private final int semanticIndex;
    private final int[][] scaleIndices;

    public Frame(final int dimension, final int semanticIndex, final int[][] scaleIndices) {
      if (dimension <= 0 || dimension > MAXIMUM_DIMENSION) {
        throw new IllegalArgumentException(
            "Dimension must be in range 1-" + MAXIMUM_DIMENSION + ".");
      }
      if (semanticIndex < 0 || semanticIndex > MAXIMUM_INDEX) {
        throw new IllegalArgumentException("Semantic index is out of range.");
      }
      if (scaleIndices == null || scaleIndices.length > MAXIMUM_COUNT) {
        throw new IllegalArgumentException("Scale token list is invalid.");
      }
      final int[][] copy = new int[scaleIndices.length][];
      for (int scale = 0; scale < scaleIndices.length; scale++) {
        if (scaleIndices[scale] == null || scaleIndices[scale].length > MAXIMUM_COUNT) {
          throw new IllegalArgumentException("Scale stage token list is invalid.");
        }
        copy[scale] = scaleIndices[scale].clone();
        for (final int token : copy[scale]) {
          if (token != FactorizedRvq.SKIP && (token < 0 || token > MAXIMUM_INDEX)) {
            throw new IllegalArgumentException("Scale token is out of range.");
          }
        }
      }
      this.dimension = dimension;
      this.semanticIndex = semanticIndex;
      this.scaleIndices = copy;
    }

    public int dimension() {
      return dimension;
    }

    public int semanticIndex() {
      return semanticIndex;
    }

    public int[][] scaleIndices() {
      final int[][] copy = new int[scaleIndices.length][];
      for (int scale = 0; scale < scaleIndices.length; scale++) {
        copy[scale] = scaleIndices[scale].clone();
      }
      return copy;
    }
  }

  private SemanticAudioRvq() {}

  public static Frame quantizeFrame(
      final float[] vector, final float[][] semanticCodebook, final float[][][][] scaleCodebooks) {
    validateVector(vector);
    validateSemanticCodebook(vector.length, semanticCodebook);
    validateScaleCodebooks(vector.length, scaleCodebooks);
    final int semanticIndex = nearestSemantic(vector, semanticCodebook);
    final float[] residual = vector.clone();
    final float[] semantic = semanticCodebook[semanticIndex];
    for (int axis = 0; axis < vector.length; axis++) {
      residual[axis] -= semantic[axis];
    }
    final int[][] scaleIndices = new int[scaleCodebooks.length][];
    for (int scale = 0; scale < scaleCodebooks.length; scale++) {
      final FactorizedRvq.Result result = FactorizedRvq.quantize(residual, scaleCodebooks[scale]);
      scaleIndices[scale] = result.indices();
      final float[] reconstruction = result.reconstruction();
      for (int axis = 0; axis < vector.length; axis++) {
        residual[axis] -= reconstruction[axis];
      }
    }
    return new Frame(vector.length, semanticIndex, scaleIndices);
  }

  public static float[] reconstruct(
      final Frame frame, final float[][] semanticCodebook, final float[][][][] scaleCodebooks) {
    final float[][] prefixes = progressiveReconstruction(frame, semanticCodebook, scaleCodebooks);
    return prefixes[prefixes.length - 1].clone();
  }

  public static float[] reconstruct(
      final Frame frame,
      final float[][] semanticCodebook,
      final float[][][][] scaleCodebooks,
      final ProgressiveHint hint) {
    final float[][] prefixes =
        progressiveReconstruction(frame, semanticCodebook, scaleCodebooks, hint);
    return prefixes[prefixes.length - 1].clone();
  }

  public static float[][] progressiveReconstruction(
      final Frame frame, final float[][] semanticCodebook, final float[][][][] scaleCodebooks) {
    validateFrameAndCodebooks(frame, semanticCodebook, scaleCodebooks);
    return progressiveReconstructionUpTo(
        frame, semanticCodebook, scaleCodebooks, frame.scaleIndices().length);
  }

  public static float[][] progressiveReconstruction(
      final Frame frame,
      final float[][] semanticCodebook,
      final float[][][][] scaleCodebooks,
      final ProgressiveHint hint) {
    if (hint == null) throw new IllegalArgumentException("Progressive hint must not be null.");
    validateFrameAndCodebooks(frame, semanticCodebook, scaleCodebooks);
    return progressiveReconstructionUpTo(
        frame,
        semanticCodebook,
        scaleCodebooks,
        allowedScaleCount(frame.scaleIndices().length, hint));
  }

  public static void writeFrame(final BitOutputStream output, final Frame frame) {
    if (frame == null) throw new IllegalArgumentException("Frame must not be null.");
    writeFrameUpTo(output, frame, frame.scaleIndices().length);
  }

  public static void writeFrame(
      final BitOutputStream output, final Frame frame, final ProgressiveHint hint) {
    if (hint == null) throw new IllegalArgumentException("Progressive hint must not be null.");
    if (frame == null) throw new IllegalArgumentException("Frame must not be null.");
    writeFrameUpTo(output, frame, allowedScaleCount(frame.scaleIndices().length, hint));
  }

  public static Frame readFrame(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    return readFrameUpTo(input, null);
  }

  /**
   * Reads a prefix frame for the hint's allowed quality layers. Scale tokens beyond the allowed
   * layers remain unread in the input stream.
   */
  public static Frame readFrame(final BitInputStream input, final ProgressiveHint hint) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    if (hint == null) throw new IllegalArgumentException("Progressive hint must not be null.");
    return readFrameUpTo(input, hint);
  }

  private static float[][] progressiveReconstructionUpTo(
      final Frame frame,
      final float[][] semanticCodebook,
      final float[][][][] scaleCodebooks,
      final int scaleLimit) {
    final int[][] scaleIndices = frame.scaleIndices();
    final float[][] prefixes = new float[scaleLimit + 1][];
    prefixes[0] = semanticCodebook[frame.semanticIndex()].clone();
    for (int scale = 0; scale < scaleLimit; scale++) {
      final float[] decoded = FactorizedRvq.reconstruct(scaleIndices[scale], scaleCodebooks[scale]);
      final float[] cumulative = prefixes[scale].clone();
      for (int axis = 0; axis < cumulative.length; axis++) {
        cumulative[axis] += decoded[axis];
      }
      prefixes[scale + 1] = cumulative;
    }
    return prefixes;
  }

  private static void writeFrameUpTo(
      final BitOutputStream output, final Frame frame, final int scaleLimit) {
    if (output == null) throw new IllegalArgumentException("Output must not be null.");
    final int[][] scaleIndices = frame.scaleIndices();
    new UnsignedInteger(frame.dimension(), DIMENSION_BITS).writeTo(output);
    new UnsignedInteger(frame.semanticIndex(), TOKEN_BITS).writeTo(output);
    new UnsignedInteger(scaleLimit, COUNT_BITS).writeTo(output);
    for (int scale = 0; scale < scaleLimit; scale++) {
      final int[] stageIndices = scaleIndices[scale];
      new UnsignedInteger(stageIndices.length, COUNT_BITS).writeTo(output);
      for (final int token : stageIndices) {
        new UnsignedInteger(token == FactorizedRvq.SKIP ? SKIP_TOKEN : token, TOKEN_BITS)
            .writeTo(output);
      }
    }
  }

  private static Frame readFrameUpTo(final BitInputStream input, final ProgressiveHint hint) {
    final int dimension = (int) new UnsignedInteger(DIMENSION_BITS).readFrom(input).value();
    final int semanticIndex = (int) new UnsignedInteger(TOKEN_BITS).readFrom(input).value();
    final int scaleCount = (int) new UnsignedInteger(COUNT_BITS).readFrom(input).value();
    final int scaleLimit = hint == null ? scaleCount : allowedScaleCount(scaleCount, hint);
    final int[][] scaleIndices = new int[scaleLimit][];
    for (int scale = 0; scale < scaleLimit; scale++) {
      final int stageCount = (int) new UnsignedInteger(COUNT_BITS).readFrom(input).value();
      final int[] stageIndices = new int[stageCount];
      for (int stage = 0; stage < stageCount; stage++) {
        final int token = (int) new UnsignedInteger(TOKEN_BITS).readFrom(input).value();
        if (token == SKIP_TOKEN) {
          stageIndices[stage] = FactorizedRvq.SKIP;
        } else if (token > MAXIMUM_INDEX) {
          throw new IllegalArgumentException("Encoded RVQ token is out of range.");
        } else {
          stageIndices[stage] = token;
        }
      }
      scaleIndices[scale] = stageIndices;
    }
    return new Frame(dimension, semanticIndex, scaleIndices);
  }

  private static int allowedScaleCount(final int scaleCount, final ProgressiveHint hint) {
    int allowed = 0;
    for (int scale = 0; scale < scaleCount; scale++) {
      if (hint.allowsQualityLayer(scale + 1)) {
        allowed++;
      } else {
        break;
      }
    }
    return allowed;
  }

  private static void validateFrameAndCodebooks(
      final Frame frame, final float[][] semanticCodebook, final float[][][][] scaleCodebooks) {
    if (frame == null) throw new IllegalArgumentException("Frame must not be null.");
    validateSemanticCodebook(frame.dimension(), semanticCodebook);
    validateScaleCodebooks(frame.dimension(), scaleCodebooks);
    final int[][] scaleIndices = frame.scaleIndices();
    if (scaleIndices.length > scaleCodebooks.length) {
      throw new IllegalArgumentException("Frame scale count exceeds available codebooks.");
    }
    if (frame.semanticIndex() >= semanticCodebook.length) {
      throw new IllegalArgumentException("Semantic token is outside its codebook.");
    }
    for (int scale = 0; scale < scaleIndices.length; scale++) {
      if (scaleIndices[scale].length != scaleCodebooks[scale].length) {
        throw new IllegalArgumentException("Frame scale stage count does not match codebooks.");
      }
    }
  }

  private static int nearestSemantic(final float[] vector, final float[][] codebook) {
    int best = -1;
    double bestDistance = Double.MAX_VALUE;
    for (int entry = 0; entry < codebook.length; entry++) {
      double distance = 0.0;
      for (int axis = 0; axis < vector.length; axis++) {
        final double difference = vector[axis] - codebook[entry][axis];
        distance += difference * difference;
      }
      if (distance < bestDistance) {
        bestDistance = distance;
        best = entry;
      }
    }
    return best;
  }

  private static void validateVector(final float[] vector) {
    if (vector == null || vector.length == 0) {
      throw new IllegalArgumentException("Vector must not be null or empty.");
    }
    for (final float value : vector) {
      if (!Float.isFinite(value)) {
        throw new IllegalArgumentException("Vector values must be finite.");
      }
    }
  }

  private static void validateSemanticCodebook(
      final int dimension, final float[][] semanticCodebook) {
    if (semanticCodebook == null || semanticCodebook.length == 0) {
      throw new IllegalArgumentException("Semantic codebook must not be null or empty.");
    }
    for (final float[] entry : semanticCodebook) {
      validateEntry(dimension, entry);
    }
  }

  private static void validateScaleCodebooks(
      final int dimension, final float[][][][] scaleCodebooks) {
    if (scaleCodebooks == null) {
      throw new IllegalArgumentException("Scale codebooks must not be null.");
    }
    for (final float[][][] stages : scaleCodebooks) {
      if (stages == null || stages.length == 0) {
        throw new IllegalArgumentException("Scale stage list must not be null or empty.");
      }
      for (final float[][] stage : stages) {
        if (stage == null || stage.length == 0) {
          throw new IllegalArgumentException("Scale codebook stage must not be null or empty.");
        }
        for (final float[] entry : stage) {
          validateEntry(dimension, entry);
        }
      }
    }
  }

  private static void validateEntry(final int dimension, final float[] entry) {
    if (entry == null || entry.length != dimension) {
      throw new IllegalArgumentException("Codebook entry dimension mismatch.");
    }
    for (final float value : entry) {
      if (!Float.isFinite(value)) {
        throw new IllegalArgumentException("Codebook values must be finite.");
      }
    }
  }
}

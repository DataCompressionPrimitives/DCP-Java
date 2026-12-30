/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.transform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Composes zero or more {@link BitStreamTransform} stages ahead of a terminal {@link
 * BitStreamCodec}.
 *
 * <p>Encoding applies transforms in list order and then encodes the final transformed stream with
 * the terminal codec. Decoding first invokes the terminal codec and then applies the inverse
 * transforms in reverse order.
 *
 * <p><strong>Memory contract:</strong> zero stages delegate directly to the terminal codec. With
 * one or more stages, each stage boundary is materialized through one internal piping helper, so
 * memory use is O(size of the stage output) rather than constant. Stage and terminal instances must
 * be stateless/thread-safe for concurrent use.
 *
 * @param <H> immutable hint type shared by stages and terminal codec
 */
public final class ChainedBitStreamCodec<H> implements BitStreamCodec<H> {

  private interface PipeAction<H> {
    void run(BitOutputStream output, BitInputStream input, H hint);
  }

  private final List<BitStreamTransform<H>> transforms;
  private final BitStreamCodec<H> terminal;

  @SafeVarargs
  public ChainedBitStreamCodec(
      final BitStreamCodec<H> terminal, final BitStreamTransform<H>... stages) {
    this(terminal, stages == null ? null : java.util.Arrays.asList(stages));
  }

  public ChainedBitStreamCodec(
      final BitStreamCodec<H> terminal, final List<BitStreamTransform<H>> stages) {
    if (terminal == null) {
      throw new IllegalArgumentException("Terminal codec must not be null.");
    }
    if (stages == null) {
      throw new IllegalArgumentException("Transform stages must not be null.");
    }
    final List<BitStreamTransform<H>> copy = new ArrayList<>(stages.size());
    for (final BitStreamTransform<H> stage : stages) {
      if (stage == null) {
        throw new IllegalArgumentException("Transform stage must not be null.");
      }
      copy.add(stage);
    }
    this.terminal = terminal;
    this.transforms = Collections.unmodifiableList(copy);
  }

  public int stageCount() {
    return transforms.size();
  }

  @Override
  public void encodeTo(final BitOutputStream output, final BitInputStream input, final H hint) {
    if (output == null || input == null) {
      throw new IllegalArgumentException("Output and input streams must not be null.");
    }
    if (transforms.isEmpty()) {
      terminal.encodeTo(output, input, hint);
      return;
    }
    BitInputStream current = input;
    for (final BitStreamTransform<H> stage : transforms) {
      current =
          new ByteArrayBitInputStream(
              pipe(
                  current,
                  hint,
                  (stageOutput, stageInput, stageHint) ->
                      stage.forward(stageOutput, stageInput, stageHint)));
    }
    terminal.encodeTo(output, current, hint);
  }

  @Override
  public void decodeFrom(final BitInputStream input, final BitOutputStream output, final H hint) {
    if (input == null || output == null) {
      throw new IllegalArgumentException("Input and output streams must not be null.");
    }
    if (transforms.isEmpty()) {
      terminal.decodeFrom(input, output, hint);
      return;
    }
    BitInputStream current =
        new ByteArrayBitInputStream(
            pipe(
                input,
                hint,
                (decodedOutput, encodedInput, decodeHint) ->
                    terminal.decodeFrom(encodedInput, decodedOutput, decodeHint)));
    for (int index = transforms.size() - 1; index > 0; index--) {
      final BitStreamTransform<H> stage = transforms.get(index);
      current =
          new ByteArrayBitInputStream(
              pipe(
                  current,
                  hint,
                  (stageOutput, stageInput, stageHint) ->
                      stage.inverse(stageOutput, stageInput, stageHint)));
    }
    transforms.get(0).inverse(output, current, hint);
  }

  private static <H> byte[] pipe(
      final BitInputStream input, final H hint, final PipeAction<H> action) {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      action.run(output, input, hint);
      return output.toByteArray();
    }
  }
}

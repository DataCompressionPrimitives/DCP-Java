/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Small shared in-memory adapter used by examples; format-specific examples stay byte oriented. */
public final class ExampleStreams {

  private ExampleStreams() {}

  public static byte[] encode(final BitStreamCodec<Integer> codec, final byte[] input) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    codec.encodeTo(output, new ByteArrayBitInputStream(input), input.length);
    output.flushBits();
    return output.toByteArray();
  }

  public static byte[] decode(
      final BitStreamCodec<Integer> codec, final byte[] encoded, final int length) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    final BitInputStream input = new ByteArrayBitInputStream(encoded);
    codec.decodeFrom(input, output, length);
    output.flushBits();
    return output.toByteArray();
  }
}

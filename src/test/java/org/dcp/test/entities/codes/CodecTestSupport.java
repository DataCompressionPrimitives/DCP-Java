/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Test helper for invoking streaming codecs with byte arrays. */
public final class CodecTestSupport {

  private CodecTestSupport() {}

  public static <H> byte[] encode(final BitStreamCodec<H> codec, final byte[] input, final H hint) {
    if (codec == null || input == null) {
      throw new IllegalArgumentException("Codec and input must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.encodeTo(output, new ByteArrayBitInputStream(input), hint);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    output.flushBits();
    return output.toByteArray();
  }

  public static <H> byte[] decode(
      final BitStreamCodec<H> codec, final byte[] encoded, final H hint) {
    if (codec == null || encoded == null) {
      throw new IllegalArgumentException("Codec and encoded data must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.decodeFrom(new ByteArrayBitInputStream(encoded), output, hint);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    output.flushBits();
    return output.toByteArray();
  }

  public static byte[] encode(final BitStreamCodec<Integer> codec, final byte[] input) {
    return encode(codec, input, Integer.valueOf(input.length));
  }

  public static byte[] decode(
      final BitStreamCodec<Integer> codec, final byte[] encoded, final int hint) {
    return decode(codec, encoded, Integer.valueOf(hint));
  }

  public static byte[] decodeRaw(final BitStreamCodec<Integer> codec, final byte[] encoded) {
    return decode(codec, encoded, (Integer) null);
  }

  public static byte[] roundTrip(final BitStreamCodec<Integer> codec, final byte[] input) {
    final byte[] encoded = encode(codec, input);
    return decode(codec, encoded, input.length);
  }
}

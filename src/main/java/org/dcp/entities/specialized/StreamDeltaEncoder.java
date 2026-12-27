/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Streaming byte delta encoder/decoder using modulo-256 differences. */
public final class StreamDeltaEncoder implements BitStreamCodec<Integer> {

  public StreamDeltaEncoder() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Stream delta length hint must be non-negative.");
    }
    int previous = 0;
    for (int index = 0; index < hint; index++) {
      final int current = bitInputStream.readByte() & 0xFF;
      bitOutputStream.writeByte((current - previous) & 0xFF);
      previous = current;
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Stream delta length hint must be non-negative.");
    }
    int previous = 0;
    for (int index = 0; index < hint; index++) {
      previous = (previous + (bitInputStream.readByte() & 0xFF)) & 0xFF;
      bitOutputStream.writeByte(previous);
    }
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.util.ArrayList;
import java.util.HashMap;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnaryInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Associative context coder (ACB style) for byte arrays.
 *
 * <p>For each position the previous four bytes form a context. Each context stores a move-to-front
 * list of following symbols. A hit codes the list index with a unary code; a miss codes an escape
 * bit plus the literal byte.
 */
public final class AcbCodec implements BitStreamCodec<Integer> {

  public AcbCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ACB length hint must be non-negative.");
    }
    final HashMap<Long, ArrayList<Integer>> contexts = new HashMap<>();
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      final long key = contextKey(history, historyLength);
      ArrayList<Integer> predictions = contexts.get(key);
      int position = -1;
      if (predictions != null) {
        position = predictions.indexOf(symbol);
      }
      if (position >= 0) {
        bitOutputStream.writeBit(Bit.TRUE);
        new UnaryInteger(position).writeTo(bitOutputStream);
        predictions.remove(position);
        predictions.add(0, symbol);
      } else {
        bitOutputStream.writeBit(Bit.FALSE);
        new UnsignedInteger(symbol, 8).writeTo(bitOutputStream);
        if (predictions == null) {
          predictions = new ArrayList<>();
          contexts.put(key, predictions);
        }
        if (!predictions.contains(symbol)) {
          predictions.add(0, symbol);
        }
      }
      history = ((history << 8) | symbol) & CONTEXT_MASK;
      historyLength++;
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ACB length hint must be non-negative.");
    }
    final HashMap<Long, ArrayList<Integer>> contexts = new HashMap<>();
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      final long key = contextKey(history, historyLength);
      ArrayList<Integer> predictions = contexts.get(key);
      final int symbol;
      if (bitInputStream.readBit().value()) {
        if (predictions == null || predictions.isEmpty()) {
          throw new IllegalArgumentException("ACB hit in empty prediction list.");
        }
        final long positionLong = new UnaryInteger().readFrom(bitInputStream).value();
        if (positionLong < 0 || positionLong >= predictions.size()) {
          throw new IllegalArgumentException(
              String.format("ACB index out of range. Index: %d", positionLong));
        }
        final int position = (int) positionLong;
        symbol = predictions.remove(position);
        predictions.add(0, symbol);
      } else {
        symbol = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
        if (predictions == null) {
          predictions = new ArrayList<>();
          contexts.put(key, predictions);
        }
        if (!predictions.contains(symbol)) {
          predictions.add(0, symbol);
        }
      }
      bitOutputStream.writeByte(symbol);
      history = ((history << 8) | symbol) & CONTEXT_MASK;
      historyLength++;
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new AcbCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new AcbCodec(), encoded);
  }

  private static final int CONTEXT_ORDER = 4;
  private static final long CONTEXT_MASK = 0xFFFFFFFFL;

  private static long contextKey(final long history, final int historyLength) {
    final int boundedLength = Math.min(CONTEXT_ORDER, historyLength);
    return ((long) boundedLength << 32) | (history & CONTEXT_MASK);
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.util.ArrayList;
import java.util.HashMap;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.entities.primitives.UnaryInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, AcbCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, AcbCodec::decode);
  }

  private static final int CONTEXT_ORDER = 4;
  private static final long CONTEXT_MASK = 0xFFFFFFFFL;

  private static long contextKey(final long history, final int historyLength) {
    final int boundedLength = Math.min(CONTEXT_ORDER, historyLength);
    return ((long) boundedLength << 32) | (history & CONTEXT_MASK);
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
    final HashMap<Long, ArrayList<Integer>> contexts = new HashMap<>();
    long history = 0;
    int historyLength = 0;
    for (final byte inputByte : input) {
      final int symbol = inputByte & 0xFF;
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
        BitUtil.writeUnsignedLong(bitOutputStream, symbol, 8);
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
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    final long length = BitUtil.readUnsignedLong(bitInputStream, 32);
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    if (length == 0) {
      return new byte[0];
    }
    final HashMap<Long, ArrayList<Integer>> contexts = new HashMap<>();
    long history = 0;
    int historyLength = 0;
    final byte[] output = new byte[(int) length];
    for (int index = 0; index < output.length; index++) {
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
        final long literal = BitUtil.readUnsignedLong(bitInputStream, 8);
        symbol = (int) literal;
        if (predictions == null) {
          predictions = new ArrayList<>();
          contexts.put(key, predictions);
        }
        if (!predictions.contains(symbol)) {
          predictions.add(0, symbol);
        }
      }
      output[index] = (byte) symbol;
      history = ((history << 8) | symbol) & CONTEXT_MASK;
      historyLength++;
    }
    return output;
  }
}

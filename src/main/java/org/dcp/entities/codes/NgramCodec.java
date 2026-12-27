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
import java.util.HashMap;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Fixed-order N-gram (order-N Markov context) codec for byte arrays.
 *
 * <p>Each context of up to {@code order} preceding bytes maintains smoothed symbol counts (count +
 * 1 for every symbol 0..255). Symbols are arithmetic coded using that distribution and counts are
 * rescaled when they grow large.
 */
public final class NgramCodec implements BitStreamCodec<Integer> {

  public NgramCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, NgramCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, NgramCodec::decode);
  }

  private static final int MAXIMUM_ORDER = 6;
  private static final int RESCALE_THRESHOLD = 1 << 14;

  private static final class Context {
    final int[] counts = new int[256];
    int total = 0;

    void increment(final int symbol) {
      counts[symbol]++;
      total++;
      if (total >= RESCALE_THRESHOLD) {
        total = 0;
        for (int index = 0; index < 256; index++) {
          counts[index] = (counts[index] + 1) >>> 1;
          total += counts[index];
        }
      }
    }
  }

  private static long contextKey(final long history, final int historyLength, final int order) {
    final int boundedLength = Math.min(order, historyLength);
    if (boundedLength == 0) return 0L;
    final long mask = (1L << (boundedLength * 8)) - 1;
    return ((long) boundedLength << 56) | (history & mask);
  }

  public static byte[] encode(final byte[] input) {
    return encode(input, 4);
  }

  public static byte[] encode(final byte[] input, final int order) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    if (order < 1 || order > MAXIMUM_ORDER) {
      throw new IllegalArgumentException(
          String.format("N-gram order must be in range 1-6. Order: %d", order));
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
    BitUtil.writeUnsignedLong(bitOutputStream, order, 8);
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    final long historyMask = (1L << (MAXIMUM_ORDER * 8)) - 1;
    long history = 0;
    int historyLength = 0;
    for (final byte inputByte : input) {
      final int symbol = inputByte & 0xFF;
      final long key = contextKey(history, historyLength, order);
      Context context = contexts.get(key);
      if (context == null) {
        context = new Context();
        contexts.put(key, context);
      }
      final long totalWeight = context.total + 256L;
      long cumulative = 0;
      for (int candidate = 0; candidate < symbol; candidate++) {
        cumulative += context.counts[candidate] + 1L;
      }
      final long weight = context.counts[symbol] + 1L;
      encoder.encode(cumulative, cumulative + weight, totalWeight);
      context.increment(symbol);
      history = ((history << 8) | symbol) & historyMask;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
    encoder.finish();
    BitUtil.writeUnsignedLong(bitOutputStream, 0, 32);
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
    final int order = (int) BitUtil.readUnsignedLong(bitInputStream, 8);
    if (order < 1 || order > MAXIMUM_ORDER) {
      throw new IllegalArgumentException(
          String.format("N-gram order out of range. Order: %d", order));
    }
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    final long historyMask = (1L << (MAXIMUM_ORDER * 8)) - 1;
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < output.length; index++) {
      final long key = contextKey(history, historyLength, order);
      Context context = contexts.get(key);
      if (context == null) {
        context = new Context();
        contexts.put(key, context);
      }
      final long totalWeight = context.total + 256L;
      final long value = decoder.value(totalWeight);
      long cumulative = 0;
      int symbol = -1;
      for (int candidate = 0; candidate < 256; candidate++) {
        final long weight = context.counts[candidate] + 1L;
        if (value < cumulative + weight) {
          symbol = candidate;
          decoder.update(cumulative, cumulative + weight, totalWeight);
          break;
        }
        cumulative += weight;
      }
      if (symbol < 0) {
        throw new IllegalArgumentException("N-gram decoded symbol out of range.");
      }
      context.increment(symbol);
      output[index] = (byte) symbol;
      history = ((history << 8) | symbol) & historyMask;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
    return output;
  }
}

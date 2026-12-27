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
 * Prediction by Partial Matching (PPM) codec for byte arrays.
 *
 * <p>Uses contexts up to order 5 with escape method C (escape weight equals the number of distinct
 * symbols in the context) and a uniform order -1 model. Counts are rescaled when they grow large.
 */
public final class PpmCodec implements BitStreamCodec<Integer> {

  public PpmCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, PpmCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, PpmCodec::decode);
  }

  private static final int MAXIMUM_ORDER = 5;
  private static final int RESCALE_THRESHOLD = 1 << 14;
  private static final long HISTORY_MASK = (1L << (MAXIMUM_ORDER * 8)) - 1;

  private static final class Context {
    final int[] counts = new int[256];
    int total = 0;
    int distinct = 0;

    void increment(final int symbol) {
      if (counts[symbol] == 0) distinct++;
      counts[symbol]++;
      total++;
      if (total >= RESCALE_THRESHOLD) {
        total = 0;
        distinct = 0;
        for (int index = 0; index < 256; index++) {
          if (counts[index] > 0) {
            counts[index] = (counts[index] + 1) >>> 1;
            total += counts[index];
            distinct++;
          }
        }
      }
    }
  }

  private static long contextKey(final long history, final int order) {
    if (order == 0) return 0L;
    final long mask = (1L << (order * 8)) - 1;
    return ((long) order << 56) | (history & mask);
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
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    long history = 0;
    int historyLength = 0;
    for (final byte inputByte : input) {
      final int symbol = inputByte & 0xFF;
      boolean found = false;
      for (int order = Math.min(MAXIMUM_ORDER, historyLength); order >= 0; order--) {
        final Context context = contexts.get(contextKey(history, order));
        if (context == null) continue;
        final long escapeWeight = context.distinct;
        final long totalWeight = context.total + escapeWeight;
        final int symbolCount = context.counts[symbol];
        if (symbolCount > 0) {
          long cumulative = 0;
          for (int index = 0; index < symbol; index++) {
            cumulative += context.counts[index];
          }
          encoder.encode(cumulative, cumulative + symbolCount, totalWeight);
          found = true;
          break;
        } else {
          encoder.encode(context.total, totalWeight, totalWeight);
        }
      }
      if (!found) {
        encoder.encode(symbol, symbol + 1, 256);
      }
      updateContexts(contexts, history, historyLength, symbol);
      history = ((history << 8) | symbol) & HISTORY_MASK;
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
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    long history = 0;
    int historyLength = 0;
    for (int outputIndex = 0; outputIndex < output.length; outputIndex++) {
      int symbol = -1;
      for (int order = Math.min(MAXIMUM_ORDER, historyLength); order >= 0; order--) {
        final Context context = contexts.get(contextKey(history, order));
        if (context == null) continue;
        final long escapeWeight = context.distinct;
        final long totalWeight = context.total + escapeWeight;
        final long value = decoder.value(totalWeight);
        if (value < context.total) {
          long cumulative = 0;
          for (int candidate = 0; candidate < 256; candidate++) {
            final long next = cumulative + context.counts[candidate];
            if (value < next) {
              symbol = candidate;
              decoder.update(cumulative, next, totalWeight);
              break;
            }
            cumulative = next;
          }
          if (symbol < 0) {
            throw new IllegalArgumentException("PPM context decoding failed.");
          }
          break;
        } else {
          decoder.update(context.total, totalWeight, totalWeight);
        }
      }
      if (symbol < 0) {
        final long value = decoder.value(256);
        if (value < 0 || value >= 256) {
          throw new IllegalArgumentException("PPM order -1 value out of range.");
        }
        symbol = (int) value;
        decoder.update(symbol, symbol + 1, 256);
      }
      output[outputIndex] = (byte) symbol;
      updateContexts(contexts, history, historyLength, symbol);
      history = ((history << 8) | symbol) & HISTORY_MASK;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
    return output;
  }

  private static void updateContexts(
      final HashMap<Long, Context> contexts,
      final long history,
      final int historyLength,
      final int symbol) {
    for (int order = 0; order <= Math.min(MAXIMUM_ORDER, historyLength); order++) {
      final long key = contextKey(history, order);
      Context context = contexts.get(key);
      if (context == null) {
        context = new Context();
        contexts.put(key, context);
      }
      context.increment(symbol);
    }
  }
}

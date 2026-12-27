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

import static org.dcp.entities.Constants.BITS_IN_AN_INT;
import static org.dcp.entities.Constants.BITS_IN_A_BYTE;
import static org.dcp.entities.Constants.SYMBOL_COUNT;

import java.util.HashMap;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Prediction by Partial Matching (PPM) codec for byte streams.
 *
 * <p>Uses contexts up to order 5 with escape method C and a uniform order -1 model. The streaming
 * decoder needs only the hint of how many bytes to decode.
 */
public final class PpmCodec implements BitStreamCodec<Integer> {

  private static final int MAXIMUM_ORDER = 5;
  private static final int RESCALE_THRESHOLD = 1 << 14;
  private static final long HISTORY_MASK = (1L << (MAXIMUM_ORDER * BITS_IN_A_BYTE)) - 1;

  public PpmCodec() {}

  private static final class Context {
    final int[] counts = new int[SYMBOL_COUNT];
    int total = 0;
    int distinct = 0;

    void increment(final int symbol) {
      if (counts[symbol] == 0) distinct++;
      counts[symbol]++;
      total++;
      if (total >= RESCALE_THRESHOLD) {
        total = 0;
        distinct = 0;
        for (int index = 0; index < SYMBOL_COUNT; index++) {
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
    final long mask = (1L << (order * BITS_IN_A_BYTE)) - 1;
    return ((long) order << 56) | (history & mask);
  }

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("PPM length hint must be non-negative.");
    }
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      boolean found = false;
      for (int order = Math.min(MAXIMUM_ORDER, historyLength); order >= 0; order--) {
        final Context context = contexts.get(contextKey(history, order));
        if (context == null) continue;
        final long escapeWeight = context.distinct;
        final long totalWeight = context.total + escapeWeight;
        final int symbolCount = context.counts[symbol];
        if (symbolCount > 0) {
          long cumulative = 0;
          for (int candidate = 0; candidate < symbol; candidate++) {
            cumulative += context.counts[candidate];
          }
          encoder.encode(cumulative, cumulative + symbolCount, totalWeight);
          found = true;
          break;
        } else {
          encoder.encode(context.total, totalWeight, totalWeight);
        }
      }
      if (!found) {
        encoder.encode(symbol, symbol + 1, SYMBOL_COUNT);
      }
      updateContexts(contexts, history, historyLength, symbol);
      history = ((history << BITS_IN_A_BYTE) | symbol) & HISTORY_MASK;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
    encoder.finish();
    new UnsignedInteger(0, BITS_IN_AN_INT).writeTo(bitOutputStream);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("PPM length hint must be non-negative.");
    }
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      int symbol = -1;
      for (int order = Math.min(MAXIMUM_ORDER, historyLength); order >= 0; order--) {
        final Context context = contexts.get(contextKey(history, order));
        if (context == null) continue;
        final long escapeWeight = context.distinct;
        final long totalWeight = context.total + escapeWeight;
        final long value = decoder.value(totalWeight);
        if (value < context.total) {
          long cumulative = 0;
          for (int candidate = 0; candidate < SYMBOL_COUNT; candidate++) {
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
        final long value = decoder.value(SYMBOL_COUNT);
        if (value < 0 || value >= SYMBOL_COUNT) {
          throw new IllegalArgumentException("PPM order -1 value out of range.");
        }
        symbol = (int) value;
        decoder.update(symbol, symbol + 1, SYMBOL_COUNT);
      }
      bitOutputStream.writeByte(symbol);
      updateContexts(contexts, history, historyLength, symbol);
      history = ((history << BITS_IN_A_BYTE) | symbol) & HISTORY_MASK;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new PpmCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new PpmCodec(), encoded);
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

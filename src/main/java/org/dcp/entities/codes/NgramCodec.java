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
 * Fixed-order N-gram (order-N Markov context) codec for byte streams.
 *
 * <p>Each context of up to {@code order} preceding bytes maintains smoothed symbol counts (count +
 * 1 for every symbol 0..255). Symbols are arithmetic coded and the decoder needs only the hint of
 * how many bytes to decode.
 */
public final class NgramCodec implements BitStreamCodec<Integer> {

  private static final int MAXIMUM_ORDER = 6;
  private static final int DEFAULT_ORDER = 4;
  private static final int RESCALE_THRESHOLD = 1 << 14;

  private final int order;

  public NgramCodec() {
    this(DEFAULT_ORDER);
  }

  public NgramCodec(final int order) {
    if (order < 1 || order > MAXIMUM_ORDER) {
      throw new IllegalArgumentException(
          String.format("N-gram order must be in range 1-6. Order: %d", order));
    }
    this.order = order;
  }

  private static final class Context {
    final int[] counts = new int[SYMBOL_COUNT];
    int total = 0;

    void increment(final int symbol) {
      counts[symbol]++;
      total++;
      if (total >= RESCALE_THRESHOLD) {
        total = 0;
        for (int index = 0; index < SYMBOL_COUNT; index++) {
          counts[index] = (counts[index] + 1) >>> 1;
          total += counts[index];
        }
      }
    }
  }

  private static long contextKey(final long history, final int historyLength, final int order) {
    final int boundedLength = Math.min(order, historyLength);
    if (boundedLength == 0) return 0L;
    final long mask = (1L << (boundedLength * BITS_IN_A_BYTE)) - 1;
    return ((long) boundedLength << 56) | (history & mask);
  }

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("N-gram length hint must be non-negative.");
    }
    new UnsignedInteger(order, BITS_IN_A_BYTE).writeTo(bitOutputStream);
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    final long historyMask = (1L << (MAXIMUM_ORDER * BITS_IN_A_BYTE)) - 1;
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      final long key = contextKey(history, historyLength, order);
      Context context = contexts.get(key);
      if (context == null) {
        context = new Context();
        contexts.put(key, context);
      }
      final long totalWeight = context.total + SYMBOL_COUNT;
      long cumulative = 0;
      for (int candidate = 0; candidate < symbol; candidate++) {
        cumulative += context.counts[candidate] + 1L;
      }
      final long weight = context.counts[symbol] + 1L;
      encoder.encode(cumulative, cumulative + weight, totalWeight);
      context.increment(symbol);
      history = ((history << BITS_IN_A_BYTE) | symbol) & historyMask;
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
      throw new IllegalArgumentException("N-gram length hint must be non-negative.");
    }
    final int decodedOrder =
        (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
    if (decodedOrder < 1 || decodedOrder > MAXIMUM_ORDER) {
      throw new IllegalArgumentException(
          String.format("N-gram order out of range. Order: %d", decodedOrder));
    }
    final HashMap<Long, Context> contexts = new HashMap<>();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    final long historyMask = (1L << (MAXIMUM_ORDER * BITS_IN_A_BYTE)) - 1;
    long history = 0;
    int historyLength = 0;
    for (int index = 0; index < hint; index++) {
      final long key = contextKey(history, historyLength, decodedOrder);
      Context context = contexts.get(key);
      if (context == null) {
        context = new Context();
        contexts.put(key, context);
      }
      final long totalWeight = context.total + SYMBOL_COUNT;
      final long value = decoder.value(totalWeight);
      long cumulative = 0;
      int symbol = -1;
      for (int candidate = 0; candidate < SYMBOL_COUNT; candidate++) {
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
      bitOutputStream.writeByte(symbol);
      history = ((history << BITS_IN_A_BYTE) | symbol) & historyMask;
      if (historyLength < MAXIMUM_ORDER) historyLength++;
    }
  }

  public static byte[] encode(final byte[] input) {
    return encode(input, DEFAULT_ORDER);
  }

  public static byte[] encode(final byte[] input, final int order) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new NgramCodec(order), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new NgramCodec(), encoded);
  }
}

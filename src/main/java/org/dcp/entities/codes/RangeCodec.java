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

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Adaptive order-0 range codec for byte arrays.
 *
 * <p>Uses a 32-bit range coder with byte renormalization and an adapting frequency model shared
 * with the encoder and decoder.
 */
public final class RangeCodec implements BitStreamCodec<Integer> {

  public RangeCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Range length hint must be non-negative.");
    }
    if (hint == 0) return;
    final AdaptiveModel model = new AdaptiveModel();
    long low = 0;
    long range = MASK;
    for (int index = 0; index < hint; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequencies[symbol];
      range /= model.total;
      low = (low + symbolLow * range) & MASK;
      range = (range * (symbolHigh - symbolLow)) & MASK;
      while (true) {
        final long shiftedRange = (low + range) & MASK;
        final long topBits = (low ^ shiftedRange) & MASK;
        if (topBits < TOP) {
          // Normalize.
        } else if (range < BOT) {
          range = (-low) & (BOT - 1);
        } else {
          break;
        }
        bitOutputStream.writeByte((int) ((low >>> 24) & 0xFF));
        range = (range << 8) & MASK;
        low = (low << 8) & MASK;
      }
      model.update(symbol);
    }
    for (int flushIter = 0; flushIter < 4; flushIter++) {
      bitOutputStream.writeByte((int) ((low >>> 24) & 0xFF));
      low = (low << 8) & MASK;
    }
    for (int paddingIter = 0; paddingIter < 4; paddingIter++) {
      bitOutputStream.writeByte(0);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Range length hint must be non-negative.");
    }
    if (hint == 0) return;
    final AdaptiveModel model = new AdaptiveModel();
    long code = 0;
    for (int byteIter = 0; byteIter < 4; byteIter++) {
      code = ((code << 8) | (bitInputStream.readByte() & 0xFF)) & MASK;
    }
    long low = 0;
    long range = MASK;
    for (int index = 0; index < hint; index++) {
      range /= model.total;
      final long offset = (code - low) & MASK;
      final long value = offset / range;
      final int symbol = model.symbolForValue(value);
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequencies[symbol];
      low = (low + symbolLow * range) & MASK;
      range = (range * (symbolHigh - symbolLow)) & MASK;
      while (true) {
        final long shiftedRange = (low + range) & MASK;
        final long topBits = (low ^ shiftedRange) & MASK;
        if (topBits < TOP) {
          // Normalize.
        } else if (range < BOT) {
          range = (-low) & (BOT - 1);
        } else {
          break;
        }
        code = ((code << 8) | (bitInputStream.readByte() & 0xFF)) & MASK;
        range = (range << 8) & MASK;
        low = (low << 8) & MASK;
      }
      bitOutputStream.writeByte(symbol);
      model.update(symbol);
    }
  }

  private static final int SYMBOL_COUNT = 256;
  private static final int RESCALE_THRESHOLD = 1 << 15;
  private static final long TOP = 1L << 24;
  private static final long BOT = 1L << 16;
  private static final long MASK = 0xFFFFFFFFL;

  private static final class AdaptiveModel {
    final int[] frequencies = new int[SYMBOL_COUNT];
    long total = 0;

    AdaptiveModel() {
      for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
        frequencies[symbol] = 1;
        total += frequencies[symbol];
      }
    }

    long cumulative(final int symbol) {
      long cumulative = 0;
      for (int index = 0; index < symbol; index++) {
        cumulative += frequencies[index];
      }
      return cumulative;
    }

    int symbolForValue(final long value) {
      long cumulative = 0;
      for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
        final long next = cumulative + frequencies[symbol];
        if (value < next) return symbol;
        cumulative = next;
      }
      throw new IllegalArgumentException(
          String.format("Range coder value out of range. Value: %d", value));
    }

    void update(final int symbol) {
      frequencies[symbol]++;
      total++;
      if (total >= RESCALE_THRESHOLD) {
        total = 0;
        for (int index = 0; index < SYMBOL_COUNT; index++) {
          frequencies[index] = (frequencies[index] + 1) >>> 1;
          total += frequencies[index];
        }
      }
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new RangeCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new RangeCodec(), encoded);
  }
}

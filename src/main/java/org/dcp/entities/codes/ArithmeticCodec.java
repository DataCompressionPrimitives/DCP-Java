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
import org.dcp.entities.entropy.AdaptiveFrequencyModel;
import org.dcp.entities.entropy.ArithmeticCodingEngine;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Adaptive order-0 arithmetic codec for byte arrays.
 *
 * <p>Uses a 32-bit interval coder and a synchronously adapting frequency model initialized with
 * count 1 for every byte value. Encoded data stores the original length followed by arithmetic
 * coded bits and zero padding for decoder look-ahead.
 */
public final class ArithmeticCodec implements BitStreamCodec<Integer> {

  public ArithmeticCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Arithmetic length hint must be non-negative.");
    }
    if (hint == 0) return;
    final AdaptiveFrequencyModel model = new AdaptiveFrequencyModel();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    for (int index = 0; index < hint; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequency(symbol);
      encoder.encode(symbolLow, symbolHigh, model.total());
      model.update(symbol);
    }
    encoder.finish();
    new org.dcp.entities.primitives.UnsignedInteger(0, 32).writeTo(bitOutputStream);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Arithmetic length hint must be non-negative.");
    }
    if (hint == 0) return;
    final AdaptiveFrequencyModel model = new AdaptiveFrequencyModel();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    for (int index = 0; index < hint; index++) {
      final long value = decoder.value(model.total());
      final int symbol = model.symbolForValue(value);
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequency(symbol);
      decoder.update(symbolLow, symbolHigh, model.total());
      model.update(symbol);
      bitOutputStream.writeByte(symbol);
    }
  }

  private static final int SYMBOL_COUNT = 256;
  private static final int RESCALE_THRESHOLD = 1 << 15;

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
          String.format("Arithmetic value out of range. Value: %d", value));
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
}

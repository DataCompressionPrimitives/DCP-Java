/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayOutputStream;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, RangeCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, RangeCodec::decode);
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
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    writeInt32(output, input.length);
    if (input.length == 0) {
      return output.toByteArray();
    }
    final AdaptiveModel model = new AdaptiveModel();
    long low = 0;
    long range = MASK;
    for (final byte inputByte : input) {
      final int symbol = inputByte & 0xFF;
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
        output.write((int) ((low >>> 24) & 0xFF));
        range = (range << 8) & MASK;
        low = (low << 8) & MASK;
      }
      model.update(symbol);
    }
    for (int flushIter = 0; flushIter < 4; flushIter++) {
      output.write((int) ((low >>> 24) & 0xFF));
      low = (low << 8) & MASK;
    }
    for (int paddingIter = 0; paddingIter < 4; paddingIter++) {
      output.write(0);
    }
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final long length = readUnsignedInt32(encoded, 0);
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    if (length == 0) {
      return new byte[0];
    }
    final int[] position = {4};
    final AdaptiveModel model = new AdaptiveModel();
    long code = 0;
    for (int byteIter = 0; byteIter < 4; byteIter++) {
      code = ((code << 8) | nextByte(encoded, position)) & MASK;
    }
    long low = 0;
    long range = MASK;
    final byte[] output = new byte[(int) length];
    for (int index = 0; index < output.length; index++) {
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
        code = ((code << 8) | nextByte(encoded, position)) & MASK;
        range = (range << 8) & MASK;
        low = (low << 8) & MASK;
      }
      output[index] = (byte) symbol;
      model.update(symbol);
    }
    return output;
  }

  private static int nextByte(final byte[] data, final int[] position) {
    if (position[0] >= data.length) {
      return 0;
    }
    return data[position[0]++] & 0xFF;
  }

  private static void writeInt32(final ByteArrayOutputStream output, final int value) {
    output.write((value >>> 24) & 0xFF);
    output.write((value >>> 16) & 0xFF);
    output.write((value >>> 8) & 0xFF);
    output.write(value & 0xFF);
  }

  private static long readUnsignedInt32(final byte[] data, final int offset) {
    return ((long) (data[offset] & 0xFF) << 24)
        | ((long) (data[offset + 1] & 0xFF) << 16)
        | ((long) (data[offset + 2] & 0xFF) << 8)
        | (data[offset + 3] & 0xFF);
  }
}

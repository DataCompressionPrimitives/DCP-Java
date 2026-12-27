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
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, ArithmeticCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(
        bitInputStream, bitOutputStream, hint, ArithmeticCodec::decode);
  }

  private static final int SYMBOL_COUNT = 256;
  private static final int RESCALE_THRESHOLD = 1 << 15;
  private static final long FULL_RANGE = 1L << 32;
  private static final long MASK = FULL_RANGE - 1;
  private static final long HALF = FULL_RANGE >>> 1;
  private static final long QUARTER = FULL_RANGE >>> 2;
  private static final long THREE_QUARTERS = QUARTER * 3;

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

  private static final class Encoder {
    final BitOutputStream bitOutputStream;
    long low = 0;
    long high = MASK;
    int pendingBits = 0;

    Encoder(final BitOutputStream bitOutputStream) {
      this.bitOutputStream = bitOutputStream;
    }

    void encode(final long symbolLow, final long symbolHigh, final long total) {
      final long range = high - low + 1;
      final long newLow = low + (range * symbolLow) / total;
      final long newHigh = low + (range * symbolHigh) / total - 1;
      low = newLow;
      high = newHigh;
      while (true) {
        if (high < HALF) {
          outputBit(false);
          outputPendingBits(true);
        } else if (low >= HALF) {
          outputBit(true);
          outputPendingBits(false);
          low -= HALF;
          high -= HALF;
        } else if (low >= QUARTER && high < THREE_QUARTERS) {
          pendingBits++;
          low -= QUARTER;
          high -= QUARTER;
        } else {
          break;
        }
        low = (low << 1) & MASK;
        high = ((high << 1) | 1) & MASK;
      }
    }

    void finish() {
      pendingBits++;
      if (low < QUARTER) {
        outputBit(false);
        outputPendingBits(true);
      } else {
        outputBit(true);
        outputPendingBits(false);
      }
    }

    private void outputPendingBits(final boolean bitValue) {
      for (int pending = 0; pending < pendingBits; pending++) {
        outputBit(bitValue);
      }
      pendingBits = 0;
    }

    private void outputBit(final boolean bitValue) {
      bitOutputStream.writeBit(bitValue ? Bit.TRUE : Bit.FALSE);
    }
  }

  private static final class Decoder {
    final BitInputStream bitInputStream;
    long low = 0;
    long high = MASK;
    long code = 0;

    Decoder(final BitInputStream bitInputStream) {
      this.bitInputStream = bitInputStream;
      for (int bitIter = 0; bitIter < 32; bitIter++) {
        code = ((code << 1) | bitInputStream.readBit().intValue()) & MASK;
      }
    }

    int decode(final AdaptiveModel model) {
      final long range = high - low + 1;
      final long value = (((code - low + 1) * model.total) - 1) / range;
      final int symbol = model.symbolForValue(value);
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequencies[symbol];
      final long newLow = low + (range * symbolLow) / model.total;
      final long newHigh = low + (range * symbolHigh) / model.total - 1;
      low = newLow;
      high = newHigh;
      while (true) {
        if (high < HALF) {
          // No offset adjustment needed.
        } else if (low >= HALF) {
          low -= HALF;
          high -= HALF;
          code -= HALF;
        } else if (low >= QUARTER && high < THREE_QUARTERS) {
          low -= QUARTER;
          high -= QUARTER;
          code -= QUARTER;
        } else {
          break;
        }
        low = (low << 1) & MASK;
        high = ((high << 1) | 1) & MASK;
        code = ((code << 1) | bitInputStream.readBit().intValue()) & MASK;
      }
      return symbol;
    }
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
    final AdaptiveModel model = new AdaptiveModel();
    final Encoder encoder = new Encoder(bitOutputStream);
    for (final byte inputByte : input) {
      final int symbol = inputByte & 0xFF;
      final long symbolLow = model.cumulative(symbol);
      final long symbolHigh = symbolLow + model.frequencies[symbol];
      encoder.encode(symbolLow, symbolHigh, model.total);
      model.update(symbol);
    }
    encoder.finish();
    BitUtil.writeUnsignedLong(bitOutputStream, 0, 32); // decoder look-ahead padding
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
    final AdaptiveModel model = new AdaptiveModel();
    final Decoder decoder = new Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    for (int index = 0; index < output.length; index++) {
      final int symbol = decoder.decode(model);
      output[index] = (byte) symbol;
      model.update(symbol);
    }
    return output;
  }
}

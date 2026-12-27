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
 * Context-Adaptive Binary Arithmetic Coding (CABAC) style codec for byte arrays.
 *
 * <p>Each byte is binarized as eight bits MSB-first. Every bit uses an adaptive binary context
 * indexed by its bit position within the byte and the previously coded bit.
 */
public final class CabacCodec implements BitStreamCodec<Integer> {

  public CabacCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, CabacCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, CabacCodec::decode);
  }

  private static final int CONTEXT_COUNT = 16;
  private static final long FULL_RANGE = 1L << 32;
  private static final long MASK = FULL_RANGE - 1;
  private static final long HALF = FULL_RANGE >>> 1;
  private static final long QUARTER = FULL_RANGE >>> 2;
  private static final long THREE_QUARTERS = QUARTER * 3;
  private static final int RESCALE_THRESHOLD = 1 << 15;

  private static final class BinaryModel {
    final int[] zeroCounts = new int[CONTEXT_COUNT];
    final int[] oneCounts = new int[CONTEXT_COUNT];

    BinaryModel() {
      for (int context = 0; context < CONTEXT_COUNT; context++) {
        zeroCounts[context] = 1;
        oneCounts[context] = 1;
      }
    }

    long zeroCount(final int context) {
      return zeroCounts[context];
    }

    long totalCount(final int context) {
      return zeroCounts[context] + oneCounts[context];
    }

    void update(final int context, final int bit) {
      if (bit == 0) {
        zeroCounts[context]++;
      } else {
        oneCounts[context]++;
      }
      if (zeroCounts[context] + oneCounts[context] >= RESCALE_THRESHOLD) {
        zeroCounts[context] = (zeroCounts[context] + 1) >>> 1;
        oneCounts[context] = (oneCounts[context] + 1) >>> 1;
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

    long value(final long total) {
      final long range = high - low + 1;
      return (((code - low + 1) * total) - 1) / range;
    }

    void update(final long symbolLow, final long symbolHigh, final long total) {
      final long range = high - low + 1;
      final long newLow = low + (range * symbolLow) / total;
      final long newHigh = low + (range * symbolHigh) / total - 1;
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
    final BinaryModel model = new BinaryModel();
    final Encoder encoder = new Encoder(bitOutputStream);
    for (final byte inputByte : input) {
      int previousBit = 0;
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        final int bit = (inputByte >>> bitIndex) & 1;
        final int context = (bitIndex << 1) | previousBit;
        final long zeroCount = model.zeroCount(context);
        final long total = model.totalCount(context);
        if (bit == 0) {
          encoder.encode(0, zeroCount, total);
        } else {
          encoder.encode(zeroCount, total, total);
        }
        model.update(context, bit);
        previousBit = bit;
      }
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
    final BinaryModel model = new BinaryModel();
    final Decoder decoder = new Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    for (int byteIndex = 0; byteIndex < output.length; byteIndex++) {
      int previousBit = 0;
      int value = 0;
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        final int context = (bitIndex << 1) | previousBit;
        final long zeroCount = model.zeroCount(context);
        final long total = model.totalCount(context);
        final long symbolValue = decoder.value(total);
        final int bit;
        if (symbolValue < zeroCount) {
          bit = 0;
          decoder.update(0, zeroCount, total);
        } else {
          bit = 1;
          decoder.update(zeroCount, total, total);
        }
        model.update(context, bit);
        previousBit = bit;
        value = (value << 1) | bit;
      }
      output[byteIndex] = (byte) value;
    }
    return output;
  }
}

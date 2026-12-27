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

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Range Asymmetric Numeral Systems (rANS) codec for byte arrays.
 *
 * <p>Builds an order-0 frequency table normalized to a total of 4096, serializes the table in the
 * header, encodes symbols in reverse with an rANS state, and decodes forward.
 */
public final class AnsCodec implements BitStreamCodec<Integer> {

  public AnsCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ANS length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] input = new byte[hint];
    bitInputStream.readBytes(input, 0, hint);
    final long[] counts = new long[256];
    for (final byte symbol : input) {
      counts[symbol & 0xFF]++;
    }
    final int[] frequencies = normalizeFrequencies(counts, input.length);
    final int[] cumulative = new int[256];
    final List<Integer> presentSymbols = new ArrayList<>();
    int cumulativeSum = 0;
    for (int symbol = 0; symbol < 256; symbol++) {
      cumulative[symbol] = cumulativeSum;
      if (frequencies[symbol] > 0) {
        presentSymbols.add(symbol);
      }
      cumulativeSum += frequencies[symbol];
    }
    if (cumulativeSum != TOTAL_FREQUENCY) {
      throw new IllegalStateException("ANS frequency table does not sum to total.");
    }
    bitOutputStream.writeByte((presentSymbols.size() >>> 8) & 0xFF);
    bitOutputStream.writeByte(presentSymbols.size() & 0xFF);
    for (final int symbol : presentSymbols) {
      bitOutputStream.writeByte(symbol & 0xFF);
      bitOutputStream.writeByte((frequencies[symbol] >>> 8) & 0xFF);
      bitOutputStream.writeByte(frequencies[symbol] & 0xFF);
    }
    long state = RANS_L;
    final List<Byte> emittedBytes = new ArrayList<>();
    for (int index = input.length - 1; index >= 0; index--) {
      final int symbol = input[index] & 0xFF;
      final int frequency = frequencies[symbol];
      final int cumulativeFrequency = cumulative[symbol];
      final long maximumState = ((RANS_L >>> SCALE_BITS) << 8) * frequency;
      while (state >= maximumState) {
        emittedBytes.add((byte) (state & 0xFF));
        state >>>= 8;
      }
      state = ((state / frequency) << SCALE_BITS) + (state % frequency) + cumulativeFrequency;
    }
    for (int shift = 24; shift >= 0; shift -= 8) {
      bitOutputStream.writeByte((int) ((state >>> shift) & 0xFF));
    }
    for (int index = emittedBytes.size() - 1; index >= 0; index--) {
      bitOutputStream.writeByte(emittedBytes.get(index) & 0xFF);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("ANS length hint must be non-negative.");
    }
    if (hint == 0) return;
    final int presentCount =
        ((bitInputStream.readByte() & 0xFF) << 8) | (bitInputStream.readByte() & 0xFF);
    if (presentCount < 1 || presentCount > 256) {
      throw new IllegalArgumentException(
          String.format("Frequency symbol count out of range. Count: %d", presentCount));
    }
    final int[] frequencies = new int[256];
    for (int index = 0; index < presentCount; index++) {
      final int symbol = bitInputStream.readByte() & 0xFF;
      final int frequency =
          ((bitInputStream.readByte() & 0xFF) << 8) | (bitInputStream.readByte() & 0xFF);
      if (frequency < 1 || frequency > TOTAL_FREQUENCY) {
        throw new IllegalArgumentException(
            String.format("Frequency out of range for symbol %d: %d", symbol, frequency));
      }
      frequencies[symbol] = frequency;
    }
    final int[] cumulative = new int[256];
    int cumulativeSum = 0;
    for (int symbol = 0; symbol < 256; symbol++) {
      cumulative[symbol] = cumulativeSum;
      cumulativeSum += frequencies[symbol];
    }
    if (cumulativeSum != TOTAL_FREQUENCY) {
      throw new IllegalArgumentException("Serialized frequency table is invalid.");
    }
    long state = 0;
    for (int byteIter = 0; byteIter < 4; byteIter++) {
      state = (state << 8) | (bitInputStream.readByte() & 0xFF);
    }
    if (state < RANS_L) {
      throw new IllegalArgumentException("ANS initial state is invalid.");
    }
    for (int index = 0; index < hint; index++) {
      final int slot = (int) (state & (TOTAL_FREQUENCY - 1));
      int symbol = 0;
      while (symbol < 256 && slot >= cumulative[symbol] + frequencies[symbol]) {
        symbol++;
      }
      if (symbol >= 256 || frequencies[symbol] == 0) {
        throw new IllegalArgumentException(String.format("ANS slot has no symbol. Slot: %d", slot));
      }
      bitOutputStream.writeByte(symbol);
      state = (long) frequencies[symbol] * (state >>> SCALE_BITS) + (slot - cumulative[symbol]);
      while (state < RANS_L) {
        state = (state << 8) | (bitInputStream.readByte() & 0xFF);
      }
    }
  }

  private static final int SCALE_BITS = 12;
  private static final int TOTAL_FREQUENCY = 1 << SCALE_BITS;
  private static final long RANS_L = 1L << 23;

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new AnsCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new AnsCodec(), encoded);
  }

  private static int[] normalizeFrequencies(final long[] counts, final int totalCount) {
    final int[] frequencies = new int[256];
    final List<Integer> presentSymbols = new ArrayList<>();
    for (int symbol = 0; symbol < 256; symbol++) {
      if (counts[symbol] > 0) {
        presentSymbols.add(symbol);
      }
    }
    if (presentSymbols.size() == 1) {
      frequencies[presentSymbols.get(0)] = TOTAL_FREQUENCY;
      return frequencies;
    }
    int sum = 0;
    for (final int symbol : presentSymbols) {
      final long quotient = (counts[symbol] * TOTAL_FREQUENCY) / totalCount;
      frequencies[symbol] = (int) Math.max(1L, quotient);
      sum += frequencies[symbol];
    }
    while (sum < TOTAL_FREQUENCY) {
      int bestSymbol = presentSymbols.get(0);
      for (final int symbol : presentSymbols) {
        if (counts[symbol] > counts[bestSymbol]
            || (counts[symbol] == counts[bestSymbol] && symbol < bestSymbol)) {
          bestSymbol = symbol;
        }
      }
      frequencies[bestSymbol]++;
      sum++;
    }
    while (sum > TOTAL_FREQUENCY) {
      int bestSymbol = -1;
      for (final int symbol : presentSymbols) {
        if (frequencies[symbol] > 1
            && (bestSymbol == -1
                || frequencies[symbol] > frequencies[bestSymbol]
                || (frequencies[symbol] == frequencies[bestSymbol] && symbol < bestSymbol))) {
          bestSymbol = symbol;
        }
      }
      if (bestSymbol == -1) {
        throw new IllegalStateException("Unable to normalize ANS frequencies.");
      }
      frequencies[bestSymbol]--;
      sum--;
    }
    return frequencies;
  }
}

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
import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, AnsCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, AnsCodec::decode);
  }

  private static final int SCALE_BITS = 12;
  private static final int TOTAL_FREQUENCY = 1 << SCALE_BITS;
  private static final long RANS_L = 1L << 23;

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    writeInt32(output, input.length);
    if (input.length == 0) {
      return output.toByteArray();
    }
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
    output.write((presentSymbols.size() >>> 8) & 0xFF);
    output.write(presentSymbols.size() & 0xFF);
    for (final int symbol : presentSymbols) {
      output.write(symbol & 0xFF);
      output.write((frequencies[symbol] >>> 8) & 0xFF);
      output.write(frequencies[symbol] & 0xFF);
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
    writeInt32(output, (int) state);
    for (int index = emittedBytes.size() - 1; index >= 0; index--) {
      output.write(emittedBytes.get(index) & 0xFF);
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
    int position = 4;
    if (position + 2 > encoded.length) {
      throw new IllegalArgumentException("Encoded data is truncated before frequency count.");
    }
    final int presentCount = ((encoded[position] & 0xFF) << 8) | (encoded[position + 1] & 0xFF);
    position += 2;
    if (presentCount < 1 || presentCount > 256) {
      throw new IllegalArgumentException(
          String.format("Frequency symbol count out of range. Count: %d", presentCount));
    }
    final int[] frequencies = new int[256];
    for (int index = 0; index < presentCount; index++) {
      if (position + 3 > encoded.length) {
        throw new IllegalArgumentException("Encoded data is truncated in frequency table.");
      }
      final int symbol = encoded[position] & 0xFF;
      final int frequency = ((encoded[position + 1] & 0xFF) << 8) | (encoded[position + 2] & 0xFF);
      position += 3;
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
    if (position + 4 > encoded.length) {
      throw new IllegalArgumentException("Encoded data is truncated before state.");
    }
    long state = readUnsignedInt32(encoded, position);
    position += 4;
    if (state < RANS_L) {
      throw new IllegalArgumentException("ANS initial state is invalid.");
    }
    final byte[] output = new byte[(int) length];
    for (int index = 0; index < output.length; index++) {
      final int slot = (int) (state & (TOTAL_FREQUENCY - 1));
      int symbol = 0;
      while (symbol < 256 && slot >= cumulative[symbol] + frequencies[symbol]) {
        symbol++;
      }
      if (symbol >= 256 || frequencies[symbol] == 0) {
        throw new IllegalArgumentException(String.format("ANS slot has no symbol. Slot: %d", slot));
      }
      output[index] = (byte) symbol;
      state = (long) frequencies[symbol] * (state >>> SCALE_BITS) + (slot - cumulative[symbol]);
      while (state < RANS_L) {
        if (position >= encoded.length) {
          throw new IllegalArgumentException(
              "Encoded data is truncated during ANS renormalization.");
        }
        state = (state << 8) | (encoded[position++] & 0xFF);
      }
    }
    return output;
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

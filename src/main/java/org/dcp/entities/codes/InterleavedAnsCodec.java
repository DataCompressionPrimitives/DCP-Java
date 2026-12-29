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
import org.dcp.entities.entropy.AnsFrequencyTable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Interleaved multi-state rANS codec sharing AnsCodec's normalized frequency table format. */
public final class InterleavedAnsCodec implements BitStreamCodec<Integer> {

  private static final int MAXIMUM_LANES = 8;

  private final int lanes;

  public InterleavedAnsCodec() {
    this(2);
  }

  public InterleavedAnsCodec(final int lanes) {
    if (lanes < 1 || lanes > MAXIMUM_LANES) {
      throw new IllegalArgumentException("ANS lanes must be in range 1-" + MAXIMUM_LANES);
    }
    this.lanes = lanes;
  }

  @Override
  public void encodeTo(
      final BitOutputStream output, final BitInputStream input, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Interleaved ANS length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] bytes = BitStreamCodecSupport.readBytes(input, hint);
    final long[] counts = new long[256];
    for (final byte value : bytes) counts[value & 0xFF]++;
    final int[] frequencies = AnsFrequencyTable.normalize(counts, bytes.length);
    final int[] cumulative = new int[256];
    final List<Integer> presentSymbols = new ArrayList<>();
    int cumulativeSum = 0;
    for (int symbol = 0; symbol < 256; symbol++) {
      cumulative[symbol] = cumulativeSum;
      if (frequencies[symbol] > 0) presentSymbols.add(symbol);
      cumulativeSum += frequencies[symbol];
    }
    if (cumulativeSum != AnsFrequencyTable.TOTAL_FREQUENCY) {
      throw new IllegalStateException("ANS frequency table does not sum to total.");
    }
    output.writeByte((presentSymbols.size() >>> 8) & 0xFF);
    output.writeByte(presentSymbols.size() & 0xFF);
    for (final int symbol : presentSymbols) {
      output.writeByte(symbol & 0xFF);
      output.writeByte((frequencies[symbol] >>> 8) & 0xFF);
      output.writeByte(frequencies[symbol] & 0xFF);
    }
    final long[] states = new long[lanes];
    for (int lane = 0; lane < lanes; lane++) states[lane] = AnsCodec.RANS_L;
    final List<Byte> emitted = new ArrayList<>();
    for (int index = bytes.length - 1; index >= 0; index--) {
      final int lane = index % lanes;
      final int symbol = bytes[index] & 0xFF;
      final int frequency = frequencies[symbol];
      final int cumulativeFrequency = cumulative[symbol];
      final long maximumState =
          ((AnsCodec.RANS_L >>> AnsFrequencyTable.SCALE_BITS) << 8) * frequency;
      long state = states[lane];
      while (state >= maximumState) {
        emitted.add((byte) (state & 0xFF));
        state >>>= 8;
      }
      state =
          ((state / frequency) << AnsFrequencyTable.SCALE_BITS)
              + (state % frequency)
              + cumulativeFrequency;
      states[lane] = state;
    }
    for (int lane = 0; lane < lanes; lane++) {
      final long state = states[lane];
      for (int shift = 24; shift >= 0; shift -= 8) {
        output.writeByte((int) ((state >>> shift) & 0xFF));
      }
    }
    for (int index = emitted.size() - 1; index >= 0; index--) {
      output.writeByte(emitted.get(index) & 0xFF);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Interleaved ANS length hint must be non-negative.");
    }
    if (hint == 0) return;
    final int presentCount = ((input.readByte() & 0xFF) << 8) | (input.readByte() & 0xFF);
    if (presentCount < 1 || presentCount > 256) {
      throw new IllegalArgumentException(
          String.format("Frequency symbol count out of range. Count: %d", presentCount));
    }
    final int[] frequencies = new int[256];
    for (int index = 0; index < presentCount; index++) {
      final int symbol = input.readByte() & 0xFF;
      final int frequency = ((input.readByte() & 0xFF) << 8) | (input.readByte() & 0xFF);
      if (frequency < 1 || frequency > AnsFrequencyTable.TOTAL_FREQUENCY) {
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
    if (cumulativeSum != AnsFrequencyTable.TOTAL_FREQUENCY) {
      throw new IllegalArgumentException("Serialized frequency table is invalid.");
    }
    final long[] states = new long[lanes];
    for (int lane = 0; lane < lanes; lane++) {
      long state = 0;
      for (int byteIter = 0; byteIter < 4; byteIter++) {
        state = (state << 8) | (input.readByte() & 0xFF);
      }
      if (state < AnsCodec.RANS_L) {
        throw new IllegalArgumentException("ANS initial state is invalid.");
      }
      states[lane] = state;
    }
    for (int index = 0; index < hint; index++) {
      final int lane = index % lanes;
      long state = states[lane];
      final int slot = (int) (state & (AnsFrequencyTable.TOTAL_FREQUENCY - 1));
      int symbol = 0;
      while (symbol < 256 && slot >= cumulative[symbol] + frequencies[symbol]) symbol++;
      if (symbol >= 256 || frequencies[symbol] == 0) {
        throw new IllegalArgumentException(String.format("ANS slot has no symbol. Slot: %d", slot));
      }
      output.writeByte(symbol);
      state =
          (long) frequencies[symbol] * (state >>> AnsFrequencyTable.SCALE_BITS)
              + (slot - cumulative[symbol]);
      while (state < AnsCodec.RANS_L) {
        state = (state << 8) | (input.readByte() & 0xFF);
      }
      states[lane] = state;
    }
  }
}

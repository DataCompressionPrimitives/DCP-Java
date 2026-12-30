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
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.entities.entropy.AnsFrequencyTable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Tabled asymmetric numeral systems (tANS) codec for byte arrays.
 *
 * <p>Normalizes an order-0 frequency table over a 4096-entry state table, spreads symbols with a
 * selectable placement strategy, and precomputes decode transitions so decoding performs only table
 * lookups plus fixed-width bit reads. Encoding buffers the hinted input and constructs the inverse
 * transition ranges. Instances are stateless and thread-safe.
 *
 * <p><strong>Memory contract:</strong> encoding buffers {@code hint} bytes plus O(256 + tableSize)
 * tables; decoding streams output with a fixed-size state table.
 */
public final class TansCodec implements BufferingBitStreamCodec<Long> {

  /** Symbol placement strategy for the tANS state table. */
  public enum SpreadMode {
    /** Spread symbols across the table with an odd stride to reduce clustering. */
    FAST,
    /** Place each symbol's occurrences contiguously in the table. */
    CONTIGUOUS
  }

  private static final int TABLE_LOG = AnsFrequencyTable.SCALE_BITS;
  private static final int TABLE_SIZE = 1 << TABLE_LOG;
  private static final int TABLE_MASK = TABLE_SIZE - 1;
  private static final int BYTE_MASK = 0xFF;

  private final SpreadMode spreadMode;

  public TansCodec() {
    this(SpreadMode.FAST);
  }

  public TansCodec(final SpreadMode spreadMode) {
    if (spreadMode == null) {
      throw new IllegalArgumentException("Spread mode must not be null.");
    }
    this.spreadMode = spreadMode;
  }

  public SpreadMode spreadMode() {
    return spreadMode;
  }

  @Override
  public void encodeTo(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final int length = BitStreamCodecSupport.checkedIntLength(hint, "tANS");
    if (length == 0) return;
    final byte[] bytes = BitStreamCodecSupport.readBytes(input, length);
    final long[] counts = new long[256];
    for (final byte value : bytes) counts[value & BYTE_MASK]++;
    final int[] frequencies = AnsFrequencyTable.normalize(counts, bytes.length);
    final List<Integer> presentSymbols = new ArrayList<>();
    for (int symbol = 0; symbol < frequencies.length; symbol++) {
      if (frequencies[symbol] > 0) presentSymbols.add(symbol);
    }
    writeFrequencyTable(output, frequencies, presentSymbols);
    final int[] symbolTable = buildSymbolTable(frequencies, spreadMode);
    final DecodeTable decodeTable = buildDecodeTable(frequencies, symbolTable);
    final EncodeTable encodeTable = buildEncodeTable(decodeTable);
    int state = 0;
    final List<BitGroup> groups = new ArrayList<>(bytes.length);
    for (int index = bytes.length - 1; index >= 0; index--) {
      final int symbol = bytes[index] & BYTE_MASK;
      final EncodeEntry entry = findEncodeEntry(encodeTable.entries.get(symbol), state);
      groups.add(new BitGroup(state - entry.base, entry.bits));
      state = entry.state;
    }
    BitStreamCodecSupport.writeFixedWidth(output, state, TABLE_LOG);
    for (int index = groups.size() - 1; index >= 0; index--) {
      final BitGroup group = groups.get(index);
      BitStreamCodecSupport.writeFixedWidth(output, group.value, group.bits);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Long hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("tANS length hint must be non-negative.");
    }
    if (hint == 0) return;
    final int presentCount = ((input.readByte() & BYTE_MASK) << 8) | (input.readByte() & BYTE_MASK);
    if (presentCount < 1 || presentCount > 256) {
      throw new IllegalArgumentException(
          String.format("Frequency symbol count out of range. Count: %d", presentCount));
    }
    final int[] frequencies = new int[256];
    final boolean[] seen = new boolean[256];
    for (int index = 0; index < presentCount; index++) {
      final int symbol = input.readByte() & BYTE_MASK;
      final int frequency = ((input.readByte() & BYTE_MASK) << 8) | (input.readByte() & BYTE_MASK);
      if (frequency < 1 || frequency > TABLE_SIZE) {
        throw new IllegalArgumentException(
            String.format("Frequency out of range for symbol %d: %d", symbol, frequency));
      }
      if (seen[symbol]) {
        throw new IllegalArgumentException("Duplicate symbol in tANS frequency table: " + symbol);
      }
      seen[symbol] = true;
      frequencies[symbol] = frequency;
    }
    int total = 0;
    for (final int frequency : frequencies) total += frequency;
    if (total != TABLE_SIZE) {
      throw new IllegalArgumentException("Serialized tANS frequency table is invalid.");
    }
    final int[] symbolTable = buildSymbolTable(frequencies, spreadMode);
    final DecodeTable table = buildDecodeTable(frequencies, symbolTable);
    final int initialState = (int) BitStreamCodecSupport.readFixedWidth(input, TABLE_LOG);
    if (initialState < 0 || initialState >= TABLE_SIZE) {
      throw new IllegalArgumentException("tANS initial state is out of range.");
    }
    int state = initialState;
    for (long index = 0; index < hint; index++) {
      final int symbol = table.symbol[state];
      output.writeByte(symbol);
      final int bits = table.bits[state];
      final int bitsValue = (int) BitStreamCodecSupport.readFixedWidth(input, bits);
      state = table.base[state] + bitsValue;
      if (state < 0 || state >= TABLE_SIZE) {
        throw new IllegalArgumentException("tANS transition state is out of range.");
      }
    }
  }

  private static void writeFrequencyTable(
      final BitOutputStream output, final int[] frequencies, final List<Integer> presentSymbols) {
    output.writeByte((presentSymbols.size() >>> 8) & BYTE_MASK);
    output.writeByte(presentSymbols.size() & BYTE_MASK);
    for (final int symbol : presentSymbols) {
      output.writeByte(symbol & BYTE_MASK);
      output.writeByte((frequencies[symbol] >>> 8) & BYTE_MASK);
      output.writeByte(frequencies[symbol] & BYTE_MASK);
    }
  }

  private static int[] buildSymbolTable(final int[] frequencies, final SpreadMode mode) {
    final int[] table = new int[TABLE_SIZE];
    int position = 0;
    if (mode == SpreadMode.CONTIGUOUS) {
      for (int symbol = 0; symbol < frequencies.length; symbol++) {
        for (int occurrence = 0; occurrence < frequencies[symbol]; occurrence++) {
          table[position++] = symbol;
        }
      }
      return table;
    }
    final int step = (TABLE_SIZE >> 1) + (TABLE_SIZE >> 3) + 3;
    for (int symbol = 0; symbol < frequencies.length; symbol++) {
      for (int occurrence = 0; occurrence < frequencies[symbol]; occurrence++) {
        table[position] = symbol;
        position = (position + step) & TABLE_MASK;
      }
    }
    return table;
  }

  private static DecodeTable buildDecodeTable(final int[] frequencies, final int[] symbolTable) {
    final int[] nextState = Arrays.copyOf(frequencies, frequencies.length);
    final int[] symbol = new int[TABLE_SIZE];
    final int[] bits = new int[TABLE_SIZE];
    final int[] base = new int[TABLE_SIZE];
    for (int state = 0; state < TABLE_SIZE; state++) {
      final int currentSymbol = symbolTable[state];
      final int next = nextState[currentSymbol]++;
      if (next <= 0 || next > (TABLE_SIZE << 1) - 1) {
        throw new IllegalStateException("Invalid tANS transition construction.");
      }
      final int nbBits = TABLE_LOG - (31 - Integer.numberOfLeadingZeros(next));
      if (nbBits < 0 || nbBits > TABLE_LOG) {
        throw new IllegalStateException("Invalid tANS bit count.");
      }
      final int newBase = (next << nbBits) - TABLE_SIZE;
      if (newBase < 0 || newBase + (1 << nbBits) > TABLE_SIZE) {
        throw new IllegalStateException("Invalid tANS decode range.");
      }
      symbol[state] = currentSymbol;
      bits[state] = nbBits;
      base[state] = newBase;
    }
    return new DecodeTable(symbol, bits, base);
  }

  private static EncodeTable buildEncodeTable(final DecodeTable decodeTable) {
    final List<List<EncodeEntry>> entries = new ArrayList<>(256);
    for (int symbol = 0; symbol < 256; symbol++) {
      entries.add(new ArrayList<EncodeEntry>());
    }
    for (int state = 0; state < TABLE_SIZE; state++) {
      entries
          .get(decodeTable.symbol[state])
          .add(new EncodeEntry(decodeTable.base[state], decodeTable.bits[state], state));
    }
    final List<List<EncodeEntry>> sorted = new ArrayList<>(256);
    for (final List<EncodeEntry> bucket : entries) {
      bucket.sort(Comparator.comparingInt(entry -> entry.base));
      int expected = 0;
      for (final EncodeEntry entry : bucket) {
        if (entry.base != expected) {
          throw new IllegalStateException("tANS encode ranges do not partition the state table.");
        }
        expected += 1 << entry.bits;
      }
      sorted.add(Collections.unmodifiableList(bucket));
    }
    return new EncodeTable(sorted);
  }

  private static EncodeEntry findEncodeEntry(final List<EncodeEntry> entries, final int state) {
    if (entries.isEmpty()) {
      throw new IllegalArgumentException("Symbol is absent from tANS table.");
    }
    int low = 0;
    int high = entries.size() - 1;
    while (low <= high) {
      final int middle = (low + high) >>> 1;
      final EncodeEntry entry = entries.get(middle);
      if (state < entry.base) {
        high = middle - 1;
      } else if (state >= entry.base + (1 << entry.bits)) {
        low = middle + 1;
      } else {
        return entry;
      }
    }
    throw new IllegalArgumentException("tANS encode state is not covered by the symbol table.");
  }

  private static final class DecodeTable {
    final int[] symbol;
    final int[] bits;
    final int[] base;

    DecodeTable(final int[] symbol, final int[] bits, final int[] base) {
      this.symbol = symbol;
      this.bits = bits;
      this.base = base;
    }
  }

  private static final class EncodeTable {
    final List<List<EncodeEntry>> entries;

    EncodeTable(final List<List<EncodeEntry>> entries) {
      this.entries = entries;
    }
  }

  private static final class EncodeEntry {
    final int base;
    final int bits;
    final int state;

    EncodeEntry(final int base, final int bits, final int state) {
      this.base = base;
      this.bits = bits;
      this.state = state;
    }
  }

  private static final class BitGroup {
    final int value;
    final int bits;

    BitGroup(final int value, final int bits) {
      this.value = value;
      this.bits = bits;
    }
  }
}

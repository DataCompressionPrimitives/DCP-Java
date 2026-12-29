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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Small educational FSST-style static symbol-table codec for byte/string columns.
 *
 * <p>Builds a compact dictionary of frequent 1-4 byte substrings from the input, stores the table
 * in the payload, then greedily substitutes longest matching symbols. Byte value 255 is the literal
 * escape code.
 */
public final class FsstCodec implements BitStreamCodec<Integer> {

  private static final int MAXIMUM_SYMBOL_LENGTH = 4;
  private static final int MAXIMUM_DICTIONARY_SIZE = 255;
  private static final int ESCAPE_CODE = 255;

  public FsstCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream output, final BitInputStream input, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("FSST length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] bytes = BitStreamCodecSupport.readBytes(input, hint);
    final List<byte[]> dictionary = train(bytes);
    final Map<Long, Integer> codeBySymbol = new HashMap<>();
    output.writeByte(dictionary.size());
    for (int code = 0; code < dictionary.size(); code++) {
      final byte[] symbol = dictionary.get(code);
      codeBySymbol.put(keyAt(symbol, 0, symbol.length), code);
      output.writeByte(symbol.length);
      output.writeBytes(symbol, 0, symbol.length);
    }
    int position = 0;
    while (position < bytes.length) {
      int bestLength = 0;
      int bestCode = -1;
      final int maximumLength = Math.min(MAXIMUM_SYMBOL_LENGTH, bytes.length - position);
      for (int length = maximumLength; length >= 1; length--) {
        final long key = keyAt(bytes, position, length);
        final Integer code = codeBySymbol.get(key);
        if (code != null) {
          bestLength = length;
          bestCode = code;
          break;
        }
      }
      if (bestCode >= 0) {
        output.writeByte(bestCode);
        position += bestLength;
      } else {
        output.writeByte(ESCAPE_CODE);
        output.writeByte(bytes[position] & 0xFF);
        position++;
      }
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("FSST length hint must be non-negative.");
    }
    if (hint == 0) return;
    final int dictionarySize = input.readByte() & 0xFF;
    final byte[][] dictionary = new byte[dictionarySize][];
    for (int code = 0; code < dictionarySize; code++) {
      final int length = input.readByte() & 0xFF;
      if (length < 1 || length > MAXIMUM_SYMBOL_LENGTH) {
        throw new IllegalArgumentException("Invalid FSST symbol length: " + length);
      }
      dictionary[code] = new byte[length];
      input.readBytes(dictionary[code], 0, length);
    }
    int produced = 0;
    while (produced < hint) {
      final int code = input.readByte() & 0xFF;
      if (code == ESCAPE_CODE) {
        final int literal = input.readByte() & 0xFF;
        output.writeByte(literal);
        produced++;
      } else if (code < dictionarySize) {
        final byte[] symbol = dictionary[code];
        if (produced + symbol.length > hint) {
          throw new IllegalArgumentException("FSST symbol exceeds hinted output.");
        }
        output.writeBytes(symbol, 0, symbol.length);
        produced += symbol.length;
      } else {
        throw new IllegalArgumentException("Invalid FSST symbol code: " + code);
      }
    }
  }

  private static List<byte[]> train(final byte[] input) {
    final Map<Long, Integer> counts = new HashMap<>();
    for (int position = 0; position < input.length; position++) {
      final int maximumLength = Math.min(MAXIMUM_SYMBOL_LENGTH, input.length - position);
      for (int length = 1; length <= maximumLength; length++) {
        final long key = keyAt(input, position, length);
        counts.put(key, counts.getOrDefault(key, 0) + 1);
      }
    }
    final List<Long> candidates = new ArrayList<>(counts.keySet());
    candidates.sort(
        Comparator.comparingLong((Long key) -> -(long) counts.get(key) * (int) (key >>> 32))
            .thenComparing(Comparator.reverseOrder()));
    final int limit = Math.min(MAXIMUM_DICTIONARY_SIZE, candidates.size());
    final List<byte[]> dictionary = new ArrayList<>(limit);
    for (int index = 0; index < limit; index++) {
      dictionary.add(bytesForKey(candidates.get(index)));
    }
    return dictionary;
  }

  private static long keyAt(final byte[] input, final int position, final int length) {
    long value = 0L;
    for (int index = 0; index < length; index++) {
      value = (value << 8) | (input[position + index] & 0xFFL);
    }
    return ((long) length << 32) | value;
  }

  private static byte[] bytesForKey(final long key) {
    final int length = (int) (key >>> 32);
    final long value = key & 0xFFFFFFFFL;
    final byte[] symbol = new byte[length];
    for (int index = 0; index < length; index++) {
      symbol[index] = (byte) ((value >>> (8 * (length - 1 - index))) & 0xFF);
    }
    return symbol;
  }
}

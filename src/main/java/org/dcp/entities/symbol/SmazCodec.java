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
package org.dcp.entities.symbol;

import static org.dcp.entities.Constants.BITS_IN_A_BYTE;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Smaz-style dictionary codec for short text strings.
 *
 * <p>Uses a small built-in dictionary of common byte substrings (codes below 254). Code 254 is
 * followed by a one-byte literal run length and the raw literal bytes.
 */
public final class SmazCodec implements BitStreamCodec<Integer> {

  public SmazCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Smaz length hint must be non-negative.");
    }
    encodeRecords(bitOutputStream, BitStreamCodecSupport.readBytes(bitInputStream, hint));
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Smaz length hint must be non-negative.");
    }
    int produced = 0;
    while (produced < hint) {
      final int code = (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
      if (code < DICTIONARY.length) {
        final byte[] entry = DICTIONARY[code];
        if (produced + entry.length > hint) {
          throw new IllegalArgumentException("Smaz dictionary entry exceeds hinted output.");
        }
        bitOutputStream.writeBytes(entry, 0, entry.length);
        produced += entry.length;
      } else if (code == LITERAL_ESCAPE) {
        final int length =
            (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
        if (produced + length > hint) {
          throw new IllegalArgumentException("Smaz literal exceeds hinted output.");
        }
        final byte[] literal = BitStreamCodecSupport.readBytes(bitInputStream, length);
        bitOutputStream.writeBytes(literal, 0, literal.length);
        produced += length;
      } else {
        throw new IllegalArgumentException(String.format("Unknown Smaz code: %d", code));
      }
    }
  }

  private static final int LITERAL_ESCAPE = 254;
  private static final int MAXIMUM_LITERAL_RUN = 255;

  private static final byte[][] DICTIONARY = buildDictionary();

  private static byte[][] buildDictionary() {
    final String[] entries = {
      "the ",
      "and ",
      "ing",
      "ion",
      "tion",
      " that",
      " of",
      " to",
      " in",
      " a",
      " is",
      " for",
      " on",
      " with",
      " as",
      " by",
      " at",
      "this",
      "be",
      "or",
      "an",
      "er",
      "in",
      "re",
      "on",
      "at",
      "en",
      "nd",
      "ti",
      "es",
      "te",
      "al",
      "ar",
      "st",
      "it",
      "le",
      "is",
      "ou",
      "it",
      "he",
      "se",
      "ha",
      "as",
      "to",
      "of",
      "th",
      "e ",
      "s ",
      "d ",
      "n ",
      "r ",
      "t ",
      "y ",
      "data",
      "compress",
      "primitive",
      "string",
      "code",
      "common",
      "shared",
      "header"
    };
    final List<byte[]> result = new ArrayList<>();
    for (final String entry : entries) {
      result.add(entry.getBytes(StandardCharsets.UTF_8));
    }
    return result.toArray(new byte[0][]);
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new SmazCodec(), input);
  }

  private static void encodeRecords(final BitOutputStream bitOutputStream, final byte[] input) {
    int position = 0;
    while (position < input.length) {
      int bestCode = -1;
      int bestLength = 0;
      for (int code = 0; code < DICTIONARY.length; code++) {
        final byte[] entry = DICTIONARY[code];
        if (entry.length > bestLength && matches(input, position, entry)) {
          bestCode = code;
          bestLength = entry.length;
        }
      }
      if (bestCode >= 0) {
        new UnsignedInteger(bestCode, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        position += bestLength;
      } else {
        final int runStart = position;
        int runLength = 0;
        while (position < input.length && runLength < MAXIMUM_LITERAL_RUN) {
          boolean dictionaryHit = false;
          for (final byte[] entry : DICTIONARY) {
            if (matches(input, position, entry)) {
              dictionaryHit = true;
              break;
            }
          }
          if (dictionaryHit) break;
          position++;
          runLength++;
        }
        if (runLength == 0) {
          runLength = 1;
          position++;
        }
        new UnsignedInteger(LITERAL_ESCAPE, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        new UnsignedInteger(runLength, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        BitStreamCodecSupport.writeBytes(
            bitOutputStream, java.util.Arrays.copyOfRange(input, runStart, runStart + runLength));
      }
    }
  }

  private static boolean matches(final byte[] input, final int position, final byte[] entry) {
    if (position + entry.length > input.length) return false;
    for (int index = 0; index < entry.length; index++) {
      if (input[position + index] != entry[index]) return false;
    }
    return true;
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new SmazCodec(), encoded);
  }
}

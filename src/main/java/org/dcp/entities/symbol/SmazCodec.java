/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, SmazCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, SmazCodec::decode);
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
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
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
        output.write(bestCode);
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
        output.write(LITERAL_ESCAPE);
        output.write(runLength);
        output.write(input, runStart, runLength);
      }
    }
    return output.toByteArray();
  }

  private static boolean matches(final byte[] input, final int position, final byte[] entry) {
    if (position + entry.length > input.length) return false;
    for (int index = 0; index < entry.length; index++) {
      if (input[position + index] != entry[index]) return false;
    }
    return true;
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    int position = 0;
    while (position < encoded.length) {
      final int code = encoded[position++] & 0xFF;
      if (code < DICTIONARY.length) {
        final byte[] entry = DICTIONARY[code];
        output.write(entry, 0, entry.length);
      } else if (code == LITERAL_ESCAPE) {
        if (position >= encoded.length) {
          throw new IllegalArgumentException("Smaz literal length missing.");
        }
        final int length = encoded[position++] & 0xFF;
        if (position + length > encoded.length) {
          throw new IllegalArgumentException("Smaz literal data truncated.");
        }
        output.write(encoded, position, length);
        position += length;
      } else {
        throw new IllegalArgumentException(String.format("Unknown Smaz code: %d", code));
      }
    }
    return output.toByteArray();
  }
}

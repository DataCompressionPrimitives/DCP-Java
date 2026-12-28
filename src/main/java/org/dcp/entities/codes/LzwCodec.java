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
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.symbol.Trie;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Lempel-Ziv-Welch (LZW) codec for byte streams using a {@link Trie} dictionary.
 *
 * <p>Fixed 12-bit codes cover literal bytes 0-255, CLEAR 256, END 257 and dictionary phrases
 * 258-4095. When the dictionary fills, the encoder emits CLEAR and both sides reset.
 */
public final class LzwCodec implements BitStreamCodec<Integer> {

  private static final int CODE_BITS = 12;
  private static final int CLEAR_CODE = 256;
  private static final int END_CODE = 257;
  private static final int FIRST_CODE = 258;
  private static final int MAXIMUM_CODE = 1 << CODE_BITS;

  public LzwCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("LZW length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] input = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    final Trie<Byte> dictionary = new Trie<>();
    initializeDictionary(dictionary);
    int nextCode = FIRST_CODE;
    int currentCode = -1;
    int phraseLength = 0;
    final Byte[] phrase = new Byte[hint];
    for (final byte value : input) {
      final int nextByte = value & 0xFF;
      phrase[phraseLength] = value;
      final int found = dictionary.codeFor(phrase, phraseLength + 1);
      if (found >= 0) {
        phraseLength++;
        currentCode = found;
        continue;
      }
      writeCode(bitOutputStream, currentCode);
      if (nextCode < MAXIMUM_CODE) {
        dictionary.insert(phrase, phraseLength + 1, nextCode++);
      } else {
        writeCode(bitOutputStream, CLEAR_CODE);
        dictionary.clear();
        initializeDictionary(dictionary);
        nextCode = FIRST_CODE;
      }
      phrase[0] = value;
      phraseLength = 1;
      currentCode = nextByte;
    }
    if (phraseLength > 0) {
      writeCode(bitOutputStream, currentCode);
    }
    writeCode(bitOutputStream, END_CODE);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("LZW length hint must be non-negative.");
    }
    if (hint == 0) return;
    final List<byte[]> dictionary = new ArrayList<>(MAXIMUM_CODE);
    initializeDecodeDictionary(dictionary);
    int nextCode = FIRST_CODE;
    int previousCode = -1;
    long produced = 0;
    while (true) {
      final int code = readCode(bitInputStream);
      if (code == CLEAR_CODE) {
        dictionary.clear();
        initializeDecodeDictionary(dictionary);
        nextCode = FIRST_CODE;
        previousCode = -1;
        continue;
      }
      if (code == END_CODE) break;
      if (code < 0 || code > nextCode) {
        throw new IllegalArgumentException(String.format("Invalid LZW code: %d", code));
      }
      final byte[] entry;
      if (code < dictionary.size() && dictionary.get(code) != null) {
        entry = dictionary.get(code);
      } else if (code == nextCode && previousCode >= 0) {
        final byte[] previous = dictionary.get(previousCode);
        entry = Arrays.copyOf(previous, previous.length + 1);
        entry[previous.length] = previous[0];
      } else {
        throw new IllegalArgumentException(String.format("Invalid LZW dictionary code: %d", code));
      }
      if (produced + entry.length > hint) {
        throw new IllegalArgumentException("LZW output exceeds hinted length.");
      }
      bitOutputStream.writeBytes(entry, 0, entry.length);
      produced += entry.length;
      if (previousCode >= 0 && nextCode < MAXIMUM_CODE) {
        final byte[] previous = dictionary.get(previousCode);
        final byte[] added = Arrays.copyOf(previous, previous.length + 1);
        added[previous.length] = entry[0];
        if (dictionary.size() > nextCode) {
          dictionary.set(nextCode, added);
        } else {
          dictionary.add(nextCode, added);
        }
        nextCode++;
      }
      previousCode = code;
    }
    if (produced != hint) {
      throw new IllegalArgumentException(
          String.format("LZW length mismatch. Hint: %d Actual: %d", hint, produced));
    }
  }

  private static void initializeDictionary(final Trie<Byte> dictionary) {
    final Byte[] single = new Byte[1];
    for (int value = 0; value < 256; value++) {
      single[0] = (byte) value;
      dictionary.insert(single, 1, value);
    }
  }

  private static void initializeDecodeDictionary(final List<byte[]> dictionary) {
    for (int value = 0; value < 256; value++) {
      dictionary.add(new byte[] {(byte) value});
    }
    dictionary.add(null);
    dictionary.add(null);
  }

  private static void writeCode(final BitOutputStream output, final int code) {
    new UnsignedInteger(code, CODE_BITS).writeTo(output);
  }

  private static int readCode(final BitInputStream input) {
    return (int) new UnsignedInteger(CODE_BITS).readFrom(input).value();
  }
}

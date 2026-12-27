/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Morse codec for uppercase ASCII text.
 *
 * <p>Each Morse element is written as two bits: 1 = dot, 2 = dash, 3 = word space, 0 = end of
 * character. Decoding produces uppercase characters.
 */
public final class MorseCodec {

  private static final int DOT = 1;
  private static final int DASH = 2;
  private static final int WORD_SPACE = 3;
  private static final int END = 0;

  private static final Map<Character, String> ENCODE_TABLE = buildEncodeTable();
  private static final Map<String, Character> DECODE_TABLE = buildDecodeTable();

  private MorseCodec() {}

  private static Map<Character, String> buildEncodeTable() {
    final Map<Character, String> table = new HashMap<>();
    final String[] letters = {
      ".-", "-...", "-.-.", "-..", ".", "..-.", "--.", "....", "..", ".---", "-.-", ".-..",
      "--", "-.", "---", ".--.", "--.-", ".-.", "...", "-", "..-", "...-", ".--", "-..-",
      "-.--", "--.."
    };
    for (int index = 0; index < letters.length; index++) {
      table.put((char) ('A' + index), letters[index]);
    }
    final String[] digits = {
      "-----", ".----", "..---", "...--", "....-", ".....", "-....", "--...", "---..", "----."
    };
    for (int index = 0; index < digits.length; index++) {
      table.put((char) ('0' + index), digits[index]);
    }
    table.put('.', ".-.-.-");
    table.put(',', "--..--");
    table.put('?', "..--..");
    table.put('\'', ".----.");
    table.put('!', "-.-.--");
    table.put('/', "-..-.");
    table.put('(', "-.--.");
    table.put(')', "-.--.-");
    table.put('&', ".-...");
    table.put(':', "---...");
    table.put(';', "-.-.-.");
    table.put('=', "-...-");
    table.put('+', ".-.-.");
    table.put('-', "-....-");
    table.put('_', "..--.-");
    table.put('"', ".-..-.");
    table.put('$', "...-..-");
    table.put('@', ".--.-.");
    return table;
  }

  private static Map<String, Character> buildDecodeTable() {
    final Map<String, Character> table = new HashMap<>();
    for (final Map.Entry<Character, String> entry : buildEncodeTable().entrySet()) {
      table.put(entry.getValue(), entry.getKey());
    }
    return table;
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final String text = new String(input, StandardCharsets.US_ASCII);
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, text.length(), 32);
    for (int index = 0; index < text.length(); index++) {
      final char character = text.charAt(index);
      if (character == ' ') {
        writeToken(bitOutputStream, WORD_SPACE);
        continue;
      }
      final String morse = ENCODE_TABLE.get(character);
      if (morse == null) {
        throw new IllegalArgumentException(
            String.format("Unsupported Morse character: '%c'", character));
      }
      for (int morseIter = 0; morseIter < morse.length(); morseIter++) {
        writeToken(bitOutputStream, morse.charAt(morseIter) == '.' ? DOT : DASH);
      }
      writeToken(bitOutputStream, END);
    }
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
  }

  private static void writeToken(final BitOutputStream bitOutputStream, final int token) {
    BitUtil.writeUnsignedLong(bitOutputStream, token, 2);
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
    final StringBuilder decoded = new StringBuilder((int) length);
    final StringBuilder currentMorse = new StringBuilder();
    while (decoded.length() < length) {
      final int token = (int) BitUtil.readUnsignedLong(bitInputStream, 2);
      if (token == DOT) {
        currentMorse.append('.');
      } else if (token == DASH) {
        currentMorse.append('-');
      } else if (token == END) {
        if (currentMorse.length() == 0) {
          throw new IllegalArgumentException("Empty Morse character code.");
        }
        final Character character = DECODE_TABLE.get(currentMorse.toString());
        if (character == null) {
          throw new IllegalArgumentException(String.format("Unknown Morse code: %s", currentMorse));
        }
        decoded.append(character.charValue());
        currentMorse.setLength(0);
      } else if (token == WORD_SPACE) {
        if (currentMorse.length() != 0) {
          throw new IllegalArgumentException("Word space inside Morse character.");
        }
        decoded.append(' ');
      } else {
        throw new IllegalArgumentException(String.format("Unknown Morse token: %d", token));
      }
    }
    return decoded.toString().getBytes(StandardCharsets.US_ASCII);
  }
}

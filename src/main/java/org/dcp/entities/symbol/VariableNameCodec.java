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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Variable-name coded string codec.
 *
 * <p>Alphanumeric identifiers are interned in a local name table. A first occurrence writes a
 * definition record; later occurrences write a name reference. Non-identifier bytes are written as
 * literal records.
 */
public final class VariableNameCodec implements BitStreamCodec<Integer> {

  public VariableNameCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(
        bitOutputStream, bitInputStream, hint, VariableNameCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(
        bitInputStream, bitOutputStream, hint, VariableNameCodec::decode);
  }

  private static final int RECORD_LITERAL = 0;
  private static final int RECORD_NAME_DEFINITION = 1;
  private static final int RECORD_NAME_REFERENCE = 2;

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final Map<String, Integer> names = new HashMap<>();
    int position = 0;
    while (position < input.length) {
      if (isNameCharacter(input[position])) {
        int end = position + 1;
        while (end < input.length && isNameCharacter(input[end])) {
          end++;
        }
        final String name = new String(input, position, end - position, StandardCharsets.UTF_8);
        final Integer existing = names.get(name);
        if (existing != null) {
          output.write(RECORD_NAME_REFERENCE);
          writeUint16(output, existing);
        } else {
          final int code = names.size();
          if (code > 0xFFFF) {
            throw new IllegalArgumentException("Too many variable names to encode.");
          }
          names.put(name, code);
          final byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
          if (nameBytes.length > 0xFFFF) {
            throw new IllegalArgumentException("Variable name too long.");
          }
          output.write(RECORD_NAME_DEFINITION);
          writeUint16(output, nameBytes.length);
          output.write(nameBytes, 0, nameBytes.length);
        }
        position = end;
      } else {
        output.write(RECORD_LITERAL);
        output.write(input[position++] & 0xFF);
      }
    }
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final List<byte[]> names = new ArrayList<>();
    int position = 0;
    while (position < encoded.length) {
      final int record = encoded[position++] & 0xFF;
      if (record == RECORD_LITERAL) {
        if (position >= encoded.length) {
          throw new IllegalArgumentException("Literal record truncated.");
        }
        output.write(encoded[position++] & 0xFF);
      } else if (record == RECORD_NAME_DEFINITION) {
        if (position + 2 > encoded.length) {
          throw new IllegalArgumentException("Name definition length truncated.");
        }
        final int length = ((encoded[position] & 0xFF) << 8) | (encoded[position + 1] & 0xFF);
        position += 2;
        if (position + length > encoded.length) {
          throw new IllegalArgumentException("Name definition truncated.");
        }
        final byte[] name = new byte[length];
        System.arraycopy(encoded, position, name, 0, length);
        position += length;
        names.add(name);
        output.write(name, 0, name.length);
      } else if (record == RECORD_NAME_REFERENCE) {
        if (position + 2 > encoded.length) {
          throw new IllegalArgumentException("Name reference truncated.");
        }
        final int index = ((encoded[position] & 0xFF) << 8) | (encoded[position + 1] & 0xFF);
        position += 2;
        if (index >= names.size()) {
          throw new IllegalArgumentException(
              String.format("Name reference out of range: %d", index));
        }
        final byte[] name = names.get(index);
        output.write(name, 0, name.length);
      } else {
        throw new IllegalArgumentException(String.format("Unknown record type: %d", record));
      }
    }
    return output.toByteArray();
  }

  private static boolean isNameCharacter(final byte value) {
    final int character = value & 0xFF;
    return (character >= 'a' && character <= 'z')
        || (character >= 'A' && character <= 'Z')
        || (character >= '0' && character <= '9')
        || character == '_';
  }

  private static void writeUint16(final ByteArrayOutputStream output, final int value) {
    output.write((value >>> 8) & 0xFF);
    output.write(value & 0xFF);
  }
}

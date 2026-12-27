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
import static org.dcp.entities.Constants.BITS_IN_A_SHORT;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;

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
    final BitOutputStream bitOutputStream = new ChannelBitOutputStream(Channels.newChannel(output));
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
          new UnsignedInteger(RECORD_NAME_REFERENCE, BITS_IN_A_BYTE).writeTo(bitOutputStream);
          new UnsignedInteger(existing, BITS_IN_A_SHORT).writeTo(bitOutputStream);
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
          new UnsignedInteger(RECORD_NAME_DEFINITION, BITS_IN_A_BYTE).writeTo(bitOutputStream);
          new UnsignedInteger(nameBytes.length, BITS_IN_A_SHORT).writeTo(bitOutputStream);
          BitStreamCodecSupport.writeBytes(bitOutputStream, nameBytes);
        }
        position = end;
      } else {
        new UnsignedInteger(RECORD_LITERAL, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        new UnsignedInteger(input[position] & 0xFF, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        position++;
      }
    }
    bitOutputStream.flushBits();
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final List<byte[]> names = new ArrayList<>();
    try {
      while (true) {
        final int record;
        try {
          record = (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
        } catch (RuntimeException endOfStream) {
          break;
        }
        if (record == RECORD_LITERAL) {
          output.write((int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value());
        } else if (record == RECORD_NAME_DEFINITION) {
          final int length =
              (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
          final byte[] name = BitStreamCodecSupport.readBytes(bitInputStream, length);
          names.add(name);
          output.write(name, 0, name.length);
        } else if (record == RECORD_NAME_REFERENCE) {
          final int index =
              (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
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
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException("Variable-name data truncated.", exception);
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
}

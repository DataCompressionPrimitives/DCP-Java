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
import static org.dcp.entities.Constants.BITS_IN_A_SHORT;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Variable-name coded string codec.
 *
 * <p>Alphanumeric identifiers are interned in a local name table. A first occurrence writes a
 * definition record; later occurrences write a name reference. Non-identifier bytes are written as
 * literal records. Streaming hints give the input and decoded byte lengths.
 */
public final class VariableNameCodec implements BitStreamCodec<Integer> {

  private static final int RECORD_LITERAL = 0;
  private static final int RECORD_NAME_DEFINITION = 1;
  private static final int RECORD_NAME_REFERENCE = 2;

  public VariableNameCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Variable-name length hint must be non-negative.");
    }
    encodeRecords(bitOutputStream, BitStreamCodecSupport.readBytes(bitInputStream, hint));
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Variable-name length hint must be non-negative.");
    }
    final List<byte[]> names = new ArrayList<>();
    int produced = 0;
    while (produced < hint) {
      final int record = (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
      if (record == RECORD_LITERAL) {
        bitOutputStream.writeByte(
            (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value());
        produced++;
      } else if (record == RECORD_NAME_DEFINITION) {
        final int length =
            (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
        if (produced + length > hint) {
          throw new IllegalArgumentException("Name definition exceeds hinted output length.");
        }
        final byte[] name = BitStreamCodecSupport.readBytes(bitInputStream, length);
        names.add(name);
        bitOutputStream.writeBytes(name, 0, name.length);
        produced += length;
      } else if (record == RECORD_NAME_REFERENCE) {
        final int index =
            (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
        if (index >= names.size()) {
          throw new IllegalArgumentException(
              String.format("Name reference out of range: %d", index));
        }
        final byte[] name = names.get(index);
        if (produced + name.length > hint) {
          throw new IllegalArgumentException("Name reference exceeds hinted output length.");
        }
        bitOutputStream.writeBytes(name, 0, name.length);
        produced += name.length;
      } else {
        throw new IllegalArgumentException(String.format("Unknown record type: %d", record));
      }
    }
  }

  private static void encodeRecords(final BitOutputStream bitOutputStream, final byte[] input) {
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
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new VariableNameCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new VariableNameCodec(), encoded);
  }

  private static boolean isNameCharacter(final byte value) {
    final int character = value & 0xFF;
    return (character >= 'a' && character <= 'z')
        || (character >= 'A' && character <= 'Z')
        || (character >= '0' && character <= '9')
        || character == '_';
  }
}

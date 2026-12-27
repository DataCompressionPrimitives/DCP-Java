/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Snappy block-format codec for byte arrays.
 *
 * <p>Encodes the uncompressed length as a little-endian varint followed by Snappy literal and copy
 * elements (one-byte, two-byte and four-byte offset copies are decoded; the compressor emits
 * two-byte offset copies).
 */
public final class SnappyCodec implements BitStreamCodec<Integer> {

  public SnappyCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, SnappyCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, SnappyCodec::decode);
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    writeVarint(output, input.length);
    if (input.length == 0) {
      return output.toByteArray();
    }
    final HashMap<Integer, Integer> lastPosition = new HashMap<>();
    int position = 0;
    int literalStart = 0;
    while (position + 4 <= input.length) {
      final int key = key4(input, position);
      final Integer previous = lastPosition.put(key, position);
      if (previous != null) {
        final int distance = position - previous;
        if (distance >= 1 && distance <= 65535) {
          final int limit = Math.min(256, input.length - position);
          int matchLength = 0;
          while (matchLength < limit
              && input[previous + matchLength] == input[position + matchLength]) {
            matchLength++;
          }
          if (matchLength >= 4) {
            emitLiteral(output, input, literalStart, position - literalStart);
            emitCopy(output, distance, matchLength);
            for (int index = position + 1;
                index < position + matchLength && index + 4 <= input.length;
                index++) {
              lastPosition.put(key4(input, index), index);
            }
            position += matchLength;
            literalStart = position;
            continue;
          }
        }
      }
      position++;
    }
    emitLiteral(output, input, literalStart, input.length - literalStart);
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final int[] position = {0};
    final long uncompressedLength = readVarint(encoded, position);
    if (uncompressedLength < 0 || uncompressedLength > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Snappy length out of range. Length: %d", uncompressedLength));
    }
    if (uncompressedLength == 0) {
      return new byte[0];
    }
    final byte[] output = new byte[(int) uncompressedLength];
    int outputPosition = 0;
    while (outputPosition < output.length) {
      if (position[0] >= encoded.length) {
        throw new IllegalArgumentException("Snappy data truncated before tag.");
      }
      final int tag = encoded[position[0]++] & 0xFF;
      final int type = tag & 3;
      if (type == 0) {
        final int code = tag >>> 2;
        long literalLength;
        if (code < 60) {
          literalLength = code + 1L;
        } else {
          final int lengthBytes = code - 59;
          if (position[0] + lengthBytes > encoded.length) {
            throw new IllegalArgumentException("Snappy literal length truncated.");
          }
          long value = 0;
          for (int byteIter = 0; byteIter < lengthBytes; byteIter++) {
            value |= (long) (encoded[position[0]++] & 0xFF) << (8 * byteIter);
          }
          literalLength = value + 1;
        }
        if (literalLength < 0 || literalLength > output.length - outputPosition) {
          throw new IllegalArgumentException("Snappy literal length out of range.");
        }
        final int length = (int) literalLength;
        if (position[0] + length > encoded.length) {
          throw new IllegalArgumentException("Snappy literal data truncated.");
        }
        System.arraycopy(encoded, position[0], output, outputPosition, length);
        position[0] += length;
        outputPosition += length;
      } else {
        final int length;
        final long offset;
        if (type == 1) {
          length = 4 + ((tag >>> 2) & 0x7);
          if (position[0] >= encoded.length) {
            throw new IllegalArgumentException("Snappy copy offset truncated.");
          }
          offset = ((long) ((tag >>> 5) & 0x7) << 8) | (encoded[position[0]++] & 0xFF);
        } else if (type == 2) {
          length = 1 + (tag >>> 2);
          if (position[0] + 2 > encoded.length) {
            throw new IllegalArgumentException("Snappy copy offset truncated.");
          }
          offset = (encoded[position[0]++] & 0xFF) | ((long) (encoded[position[0]++] & 0xFF) << 8);
        } else {
          length = 1 + (tag >>> 2);
          if (position[0] + 4 > encoded.length) {
            throw new IllegalArgumentException("Snappy copy offset truncated.");
          }
          offset = readLittleEndian(encoded, position[0], 4);
          position[0] += 4;
        }
        if (offset < 1 || offset > outputPosition) {
          throw new IllegalArgumentException(
              String.format(
                  "Snappy copy offset invalid. Offset: %d Position: %d", offset, outputPosition));
        }
        if (length > output.length - outputPosition) {
          throw new IllegalArgumentException("Snappy copy length exceeds output length.");
        }
        for (int index = 0; index < length; index++) {
          output[outputPosition] = output[outputPosition - (int) offset];
          outputPosition++;
        }
      }
    }
    return output;
  }

  private static int key4(final byte[] input, final int position) {
    return ((input[position] & 0xFF) << 24)
        | ((input[position + 1] & 0xFF) << 16)
        | ((input[position + 2] & 0xFF) << 8)
        | (input[position + 3] & 0xFF);
  }

  private static void emitLiteral(
      final ByteArrayOutputStream output, final byte[] input, final int start, final int length) {
    if (length <= 0) return;
    final int lengthMinusOne = length - 1;
    if (lengthMinusOne < 60) {
      output.write(lengthMinusOne << 2);
    } else {
      final int lengthBytes;
      if (lengthMinusOne <= 0xFF) {
        lengthBytes = 1;
      } else if (lengthMinusOne <= 0xFFFF) {
        lengthBytes = 2;
      } else if (lengthMinusOne <= 0xFFFFFF) {
        lengthBytes = 3;
      } else {
        lengthBytes = 4;
      }
      output.write((59 + lengthBytes) << 2);
      for (int byteIter = 0; byteIter < lengthBytes; byteIter++) {
        output.write((lengthMinusOne >>> (8 * byteIter)) & 0xFF);
      }
    }
    output.write(input, start, length);
  }

  private static void emitCopy(final ByteArrayOutputStream output, final int offset, int length) {
    while (length > 0) {
      final int chunkLength = Math.min(length, 64);
      output.write(((chunkLength - 1) << 2) | 2);
      output.write(offset & 0xFF);
      output.write((offset >>> 8) & 0xFF);
      length -= chunkLength;
    }
  }

  private static void writeVarint(final ByteArrayOutputStream output, int value) {
    while ((value & ~0x7F) != 0) {
      output.write((value & 0x7F) | 0x80);
      value >>>= 7;
    }
    output.write(value);
  }

  private static long readVarint(final byte[] data, final int[] position) {
    long value = 0;
    int shift = 0;
    while (true) {
      if (position[0] >= data.length) {
        throw new IllegalArgumentException("Snappy varint truncated.");
      }
      final int currentByte = data[position[0]++] & 0xFF;
      value |= (long) (currentByte & 0x7F) << shift;
      if ((currentByte & 0x80) == 0) return value;
      shift += 7;
      if (shift > 35) {
        throw new IllegalArgumentException("Snappy varint too long.");
      }
    }
  }

  private static long readLittleEndian(final byte[] data, final int offset, final int byteCount) {
    long value = 0;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (data[offset + byteIter] & 0xFF) << (8 * byteIter);
    }
    return value;
  }
}

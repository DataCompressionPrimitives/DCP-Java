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
package org.dcp.entities.codes;

import java.util.HashMap;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Snappy block-format codec for byte streams.
 *
 * <p>The encoder buffers its hinted input to find matches and writes Snappy literal/copy elements
 * directly. The decoder uses a fixed 64 KiB history window and writes decoded bytes as they are
 * reconstructed.
 */
public final class SnappyCodec implements BitStreamCodec<Integer> {

  private static final int WINDOW_SIZE = 1 << 16;
  private static final int WINDOW_MASK = WINDOW_SIZE - 1;

  public SnappyCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Snappy length hint must be non-negative.");
    }
    final byte[] input = new byte[hint];
    bitInputStream.readBytes(input, 0, hint);
    writeVarint(bitOutputStream, input.length);
    if (input.length == 0) return;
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
            emitLiteral(bitOutputStream, input, literalStart, position - literalStart);
            emitCopy(bitOutputStream, distance, matchLength);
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
    emitLiteral(bitOutputStream, input, literalStart, input.length - literalStart);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    final long uncompressedLength = readVarint(bitInputStream);
    if (uncompressedLength < 0 || uncompressedLength > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Snappy length out of range. Length: %d", uncompressedLength));
    }
    if (uncompressedLength == 0) return;
    final byte[] window = new byte[WINDOW_SIZE];
    long outputPosition = 0;
    while (outputPosition < uncompressedLength) {
      final int tag = bitInputStream.readByte() & 0xFF;
      final int type = tag & 3;
      if (type == 0) {
        final int code = tag >>> 2;
        long literalLength;
        if (code < 60) {
          literalLength = code + 1L;
        } else {
          final int lengthBytes = code - 59;
          long value = 0;
          for (int byteIter = 0; byteIter < lengthBytes; byteIter++) {
            value |= (long) (bitInputStream.readByte() & 0xFF) << (8 * byteIter);
          }
          literalLength = value + 1;
        }
        if (literalLength < 0 || literalLength > uncompressedLength - outputPosition) {
          throw new IllegalArgumentException("Snappy literal length out of range.");
        }
        for (long index = 0; index < literalLength; index++) {
          final int value = bitInputStream.readByte() & 0xFF;
          bitOutputStream.writeByte(value);
          window[(int) (outputPosition++ & WINDOW_MASK)] = (byte) value;
        }
      } else {
        final int length;
        final long offset;
        if (type == 1) {
          length = 4 + ((tag >>> 2) & 0x7);
          offset = ((long) ((tag >>> 5) & 0x7) << 8) | (bitInputStream.readByte() & 0xFF);
        } else if (type == 2) {
          length = 1 + (tag >>> 2);
          offset =
              (bitInputStream.readByte() & 0xFF) | ((long) (bitInputStream.readByte() & 0xFF) << 8);
        } else {
          length = 1 + (tag >>> 2);
          offset = readLittleEndian(bitInputStream, 4);
        }
        if (offset < 1 || offset > outputPosition || offset > WINDOW_SIZE) {
          throw new IllegalArgumentException(
              String.format(
                  "Snappy copy offset invalid. Offset: %d Position: %d", offset, outputPosition));
        }
        if (length > uncompressedLength - outputPosition) {
          throw new IllegalArgumentException("Snappy copy length exceeds output length.");
        }
        for (int index = 0; index < length; index++) {
          final byte value = window[(int) ((outputPosition - offset) & WINDOW_MASK)];
          bitOutputStream.writeByte(value & 0xFF);
          window[(int) (outputPosition++ & WINDOW_MASK)] = value;
        }
      }
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeRaw(new SnappyCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeRaw(new SnappyCodec(), encoded);
  }

  private static int key4(final byte[] input, final int position) {
    return ((input[position] & 0xFF) << 24)
        | ((input[position + 1] & 0xFF) << 16)
        | ((input[position + 2] & 0xFF) << 8)
        | (input[position + 3] & 0xFF);
  }

  private static void emitLiteral(
      final BitOutputStream output, final byte[] input, final int start, final int length) {
    if (length <= 0) return;
    final int lengthMinusOne = length - 1;
    if (lengthMinusOne < 60) {
      output.writeByte(lengthMinusOne << 2);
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
      output.writeByte((59 + lengthBytes) << 2);
      for (int byteIter = 0; byteIter < lengthBytes; byteIter++) {
        output.writeByte((lengthMinusOne >>> (8 * byteIter)) & 0xFF);
      }
    }
    output.writeBytes(input, start, length);
  }

  private static void emitCopy(final BitOutputStream output, final int offset, int length) {
    while (length > 0) {
      final int chunkLength = Math.min(length, 64);
      output.writeByte(((chunkLength - 1) << 2) | 2);
      output.writeByte(offset & 0xFF);
      output.writeByte((offset >>> 8) & 0xFF);
      length -= chunkLength;
    }
  }

  private static void writeVarint(final BitOutputStream output, int value) {
    while ((value & ~0x7F) != 0) {
      output.writeByte((value & 0x7F) | 0x80);
      value >>>= 7;
    }
    output.writeByte(value);
  }

  private static long readVarint(final BitInputStream input) {
    long value = 0;
    int shift = 0;
    while (true) {
      final int currentByte = input.readByte() & 0xFF;
      value |= (long) (currentByte & 0x7F) << shift;
      if ((currentByte & 0x80) == 0) return value;
      shift += 7;
      if (shift > 35) {
        throw new IllegalArgumentException("Snappy varint too long.");
      }
    }
  }

  private static long readLittleEndian(final BitInputStream input, final int byteCount) {
    long value = 0;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (input.readByte() & 0xFF) << (8 * byteIter);
    }
    return value;
  }
}

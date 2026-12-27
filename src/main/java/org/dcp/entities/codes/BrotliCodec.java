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

import static org.dcp.entities.Constants.BITS_IN_A_BYTE;

import java.util.HashMap;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Lightweight Brotli-style LZ77 codec for byte streams.
 *
 * <p>Tokens are a literal flag plus 8-bit byte, or a match flag plus a 12-bit backward distance
 * (1..4096) and 8-bit length minus three (3..258). The decoder keeps only a sliding window.
 */
public final class BrotliCodec implements BitStreamCodec<Integer> {

  private static final int WINDOW_BITS = 16;
  private static final int WINDOW_SIZE = 1 << WINDOW_BITS;
  private static final int MAXIMUM_DISTANCE = WINDOW_SIZE - 1;
  private static final int MINIMUM_MATCH = 3;
  private static final int MATCH_LENGTH_BITS = 8;
  private static final int MAXIMUM_MATCH = MINIMUM_MATCH + (1 << MATCH_LENGTH_BITS) - 1;
  private static final int KEY_BYTES = 3;

  public BrotliCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Brotli length hint must be non-negative.");
    }
    if (hint == 0) return;
    final byte[] input = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    final HashMap<Integer, Integer> lastPosition = new HashMap<>();
    int position = 0;
    while (position < input.length) {
      int matchLength = 0;
      int matchDistance = 0;
      if (position + KEY_BYTES <= input.length) {
        final int key = keyAt(input, position);
        final Integer previousPosition = lastPosition.get(key);
        if (previousPosition != null) {
          final int distance = position - previousPosition;
          if (distance > 0 && distance <= MAXIMUM_DISTANCE) {
            final int maximumLength = Math.min(MAXIMUM_MATCH, input.length - position);
            while (matchLength < maximumLength
                && input[previousPosition + matchLength] == input[position + matchLength]) {
              matchLength++;
            }
            if (matchLength >= MINIMUM_MATCH) {
              matchDistance = distance;
            } else {
              matchLength = 0;
            }
          }
        }
      }
      if (matchLength >= MINIMUM_MATCH) {
        bitOutputStream.writeBit(Bit.TRUE);
        new UnsignedInteger(matchDistance, WINDOW_BITS).writeTo(bitOutputStream);
        new UnsignedInteger(matchLength - MINIMUM_MATCH, MATCH_LENGTH_BITS)
            .writeTo(bitOutputStream);
        for (int offset = 0; offset < matchLength; offset++) {
          updateKey(lastPosition, input, position + offset);
        }
        position += matchLength;
      } else {
        bitOutputStream.writeBit(Bit.FALSE);
        new UnsignedInteger(input[position] & 0xFF, BITS_IN_A_BYTE).writeTo(bitOutputStream);
        updateKey(lastPosition, input, position);
        position++;
      }
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Brotli length hint must be non-negative.");
    }
    final byte[] window = new byte[WINDOW_SIZE];
    int outputPosition = 0;
    while (outputPosition < hint) {
      final boolean isMatch = bitInputStream.readBit().value();
      if (!isMatch) {
        final int literal =
            (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
        window[outputPosition % WINDOW_SIZE] = (byte) literal;
        bitOutputStream.writeByte(literal);
        outputPosition++;
      } else {
        final int distance =
            (int) new UnsignedInteger(WINDOW_BITS).readFrom(bitInputStream).value();
        final int matchLength =
            (int) new UnsignedInteger(MATCH_LENGTH_BITS).readFrom(bitInputStream).value()
                + MINIMUM_MATCH;
        if (distance < 1 || distance > outputPosition) {
          throw new IllegalArgumentException(
              String.format(
                  "Invalid Brotli distance. Distance: %d Position: %d", distance, outputPosition));
        }
        if (outputPosition + matchLength > hint) {
          throw new IllegalArgumentException("Brotli match exceeds declared output length.");
        }
        for (int offset = 0; offset < matchLength; offset++) {
          final byte value = window[(outputPosition - distance) % WINDOW_SIZE];
          window[outputPosition % WINDOW_SIZE] = value;
          bitOutputStream.writeByte(value & 0xFF);
          outputPosition++;
        }
      }
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new BrotliCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new BrotliCodec(), encoded);
  }

  private static int keyAt(final byte[] input, final int position) {
    int key = 0;
    for (int index = 0; index < KEY_BYTES; index++) {
      key = (key << 8) | (input[position + index] & 0xFF);
    }
    return key;
  }

  private static void updateKey(
      final HashMap<Integer, Integer> lastPosition, final byte[] input, final int position) {
    if (position + KEY_BYTES <= input.length) {
      lastPosition.put(keyAt(input, position), position);
    }
  }
}

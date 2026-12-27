/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.util.HashMap;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Lightweight Brotli-style LZ77 codec for byte arrays.
 *
 * <p>This is an educational LZ77 codec with a 64 KiB window and up to 258-byte matches, sharing the
 * sliding-window design ideas of Brotli but not the full RFC 7932 wire format.
 */
public final class BrotliCodec implements BitStreamCodec<Integer> {

  public BrotliCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, BrotliCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, BrotliCodec::decode);
  }

  private static final int WINDOW_BITS = 16;
  private static final int WINDOW_SIZE = 1 << WINDOW_BITS;
  private static final int MAXIMUM_DISTANCE = WINDOW_SIZE - 1;
  private static final int MINIMUM_MATCH = 3;
  private static final int MATCH_LENGTH_BITS = 8;
  private static final int MAXIMUM_MATCH = MINIMUM_MATCH + (1 << MATCH_LENGTH_BITS) - 1;
  private static final int KEY_BYTES = 3;

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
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
        BitUtil.writeUnsignedLong(bitOutputStream, matchDistance, WINDOW_BITS);
        BitUtil.writeUnsignedLong(bitOutputStream, matchLength - MINIMUM_MATCH, MATCH_LENGTH_BITS);
        for (int offset = 0; offset < matchLength; offset++) {
          updateKey(lastPosition, input, position + offset);
        }
        position += matchLength;
      } else {
        bitOutputStream.writeBit(Bit.FALSE);
        BitUtil.writeUnsignedLong(bitOutputStream, input[position] & 0xFF, 8);
        updateKey(lastPosition, input, position);
        position++;
      }
    }
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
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
    final byte[] output = new byte[(int) length];
    int outputPosition = 0;
    while (outputPosition < output.length) {
      final boolean isMatch = bitInputStream.readBit().value();
      if (!isMatch) {
        output[outputPosition++] = (byte) BitUtil.readUnsignedLong(bitInputStream, 8);
      } else {
        final int distance = (int) BitUtil.readUnsignedLong(bitInputStream, WINDOW_BITS);
        final int matchLength =
            (int) BitUtil.readUnsignedLong(bitInputStream, MATCH_LENGTH_BITS) + MINIMUM_MATCH;
        if (distance < 1 || distance > outputPosition) {
          throw new IllegalArgumentException(
              String.format(
                  "Invalid Brotli-style distance. Distance: %d Position: %d",
                  distance, outputPosition));
        }
        if (outputPosition + matchLength > output.length) {
          throw new IllegalArgumentException("Match exceeds declared output length.");
        }
        for (int offset = 0; offset < matchLength; offset++) {
          output[outputPosition] = output[outputPosition - distance];
          outputPosition++;
        }
      }
    }
    return output;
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

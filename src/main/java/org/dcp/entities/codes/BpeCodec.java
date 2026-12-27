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
import static org.dcp.entities.Constants.BITS_IN_A_SHORT;
import static org.dcp.entities.Constants.SYMBOL_COUNT;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Byte-level Byte Pair Encoding (BPE) codec for byte arrays.
 *
 * <p>Iteratively merges the most frequent adjacent token pair (ties broken by lexicographically
 * smaller token pair) until no pair repeats or a maximum merge count is reached. The merge table
 * and token stream are serialized in the header.
 */
public final class BpeCodec implements BitStreamCodec<Integer> {

  public BpeCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, BpeCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, BpeCodec::decode);
  }

  private static final int BASE_TOKEN_COUNT = SYMBOL_COUNT;
  private static final int SMALL_TOKEN_BITS = BITS_IN_A_BYTE;
  private static final int LARGE_TOKEN_BITS = BITS_IN_A_SHORT;
  private static final int SMALL_TOKEN_CAPACITY = 1 << SMALL_TOKEN_BITS;
  private static final int LARGE_TOKEN_CAPACITY = 1 << LARGE_TOKEN_BITS;
  private static final int TUNED_MAXIMUM_MERGES = 256;
  private static final int MAXIMUM_MERGES =
      Math.min(TUNED_MAXIMUM_MERGES, LARGE_TOKEN_CAPACITY - BASE_TOKEN_COUNT);
  private static final int MAXIMUM_EXPANSION_BYTES = 4 * 1024 * 1024;

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    if (input.length == 0) {
      BitUtil.writeUnsignedLong(bitOutputStream, 0, 32);
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
    int[] sequence = new int[input.length];
    for (int index = 0; index < input.length; index++) {
      sequence[index] = input[index] & 0xFF;
    }
    final List<int[]> merges = new ArrayList<>();
    while (merges.size() < MAXIMUM_MERGES) {
      final Map<Long, Integer> pairCounts = new HashMap<>();
      long bestPairKey = -1;
      int bestCount = 0;
      for (int index = 0; index + 1 < sequence.length; index++) {
        final long pairKey = (((long) sequence[index]) << 32) | (sequence[index + 1] & 0xFFFFFFFFL);
        final int count = pairCounts.getOrDefault(pairKey, 0) + 1;
        pairCounts.put(pairKey, count);
        if (count > bestCount
            || (count == bestCount && (bestPairKey == -1 || pairKey < bestPairKey))) {
          bestCount = count;
          bestPairKey = pairKey;
        }
      }
      if (bestCount < 2) break;
      final int left = (int) (bestPairKey >>> 32);
      final int right = (int) bestPairKey;
      final int newToken = BASE_TOKEN_COUNT + merges.size();
      merges.add(new int[] {left, right});
      final int[] nextSequence = new int[sequence.length];
      int nextLength = 0;
      for (int index = 0; index < sequence.length; ) {
        if (index + 1 < sequence.length
            && sequence[index] == left
            && sequence[index + 1] == right) {
          nextSequence[nextLength++] = newToken;
          index += 2;
        } else {
          nextSequence[nextLength++] = sequence[index++];
        }
      }
      sequence = java.util.Arrays.copyOf(nextSequence, nextLength);
    }

    BitUtil.writeUnsignedLong(bitOutputStream, sequence.length, 32);
    final int tokenBits =
        (BASE_TOKEN_COUNT + merges.size() > SMALL_TOKEN_CAPACITY)
            ? LARGE_TOKEN_BITS
            : SMALL_TOKEN_BITS;
    BitUtil.writeUnsignedLong(bitOutputStream, tokenBits, BITS_IN_A_BYTE);
    BitUtil.writeUnsignedLong(bitOutputStream, merges.size(), BITS_IN_A_SHORT);
    for (final int[] merge : merges) {
      BitUtil.writeUnsignedLong(bitOutputStream, merge[0], BITS_IN_A_SHORT);
      BitUtil.writeUnsignedLong(bitOutputStream, merge[1], BITS_IN_A_SHORT);
    }
    for (final int token : sequence) {
      BitUtil.writeUnsignedLong(bitOutputStream, token, tokenBits);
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
    final long tokenCount = BitUtil.readUnsignedLong(bitInputStream, 32);
    if (tokenCount < 0 || tokenCount > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded token count out of range. Count: %d", tokenCount));
    }
    if (tokenCount == 0) {
      return new byte[0];
    }
    final int tokenBits = (int) BitUtil.readUnsignedLong(bitInputStream, BITS_IN_A_BYTE);
    if (tokenBits != SMALL_TOKEN_BITS && tokenBits != LARGE_TOKEN_BITS) {
      throw new IllegalArgumentException(String.format("Unsupported token width: %d", tokenBits));
    }
    final int mergeCount = (int) BitUtil.readUnsignedLong(bitInputStream, BITS_IN_A_SHORT);
    final int[][] merges = new int[mergeCount][2];
    for (int mergeIter = 0; mergeIter < mergeCount; mergeIter++) {
      merges[mergeIter][0] = (int) BitUtil.readUnsignedLong(bitInputStream, BITS_IN_A_SHORT);
      merges[mergeIter][1] = (int) BitUtil.readUnsignedLong(bitInputStream, BITS_IN_A_SHORT);
    }
    final int[] tokens = new int[(int) tokenCount];
    final int totalTokens = BASE_TOKEN_COUNT + mergeCount;
    for (int tokenIter = 0; tokenIter < tokens.length; tokenIter++) {
      final long token = BitUtil.readUnsignedLong(bitInputStream, tokenBits);
      if (token < 0 || token >= totalTokens) {
        throw new IllegalArgumentException(String.format("Token out of range. Token: %d", token));
      }
      tokens[tokenIter] = (int) token;
    }

    final byte[][] expansions = new byte[totalTokens][];
    for (int symbol = 0; symbol < BASE_TOKEN_COUNT; symbol++) {
      expansions[symbol] = new byte[] {(byte) symbol};
    }
    for (int mergeIter = 0; mergeIter < mergeCount; mergeIter++) {
      final int leftToken = merges[mergeIter][0];
      final int rightToken = merges[mergeIter][1];
      final int newToken = BASE_TOKEN_COUNT + mergeIter;
      if (leftToken < 0 || leftToken >= newToken || rightToken < 0 || rightToken >= newToken) {
        throw new IllegalArgumentException("BPE merge references invalid token.");
      }
      final byte[] left = expansions[leftToken];
      final byte[] right = expansions[rightToken];
      final byte[] combined = new byte[left.length + right.length];
      System.arraycopy(left, 0, combined, 0, left.length);
      System.arraycopy(right, 0, combined, left.length, right.length);
      expansions[newToken] = combined;
      if (combined.length > MAXIMUM_EXPANSION_BYTES) {
        throw new IllegalArgumentException("BPE expansion too large.");
      }
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    long expandedSizeLong = 0;
    for (final int token : tokens) {
      final byte[] expansion = expansions[token];
      if (expansion == null) {
        throw new IllegalArgumentException("Token has no BPE expansion.");
      }
      expandedSizeLong += expansion.length;
      if (expandedSizeLong > Integer.MAX_VALUE - 8) {
        throw new IllegalArgumentException("BPE decoded output too large.");
      }
      output.write(expansion, 0, expansion.length);
    }
    return output.toByteArray();
  }
}

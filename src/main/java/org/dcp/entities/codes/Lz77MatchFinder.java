/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.util.Arrays;

/**
 * Readable LZ77 sliding-window match finder using 3-byte hash chains.
 *
 * <p>Callers insert positions in increasing order and ask for the longest earlier match at each
 * position. The chain length is bounded to keep pathological inputs predictable.
 */
public final class Lz77MatchFinder {

  public static final class Match {
    public static final Match NONE = new Match(0, 0);

    public final int length;
    public final int distance;

    public Match(final int length, final int distance) {
      this.length = length;
      this.distance = distance;
    }

    public boolean found() {
      return length > 0;
    }
  }

  private static final int HASH_BITS = 16;
  private static final int HASH_SIZE = 1 << HASH_BITS;
  private static final int HASH_MULTIPLIER = 0x1E35A7BD;

  private final byte[] input;
  private final int windowSize;
  private final int minimumMatch;
  private final int maximumMatch;
  private final int chainLimit;
  private final int[] head = new int[HASH_SIZE];
  private final int[] previous;

  public Lz77MatchFinder(
      final byte[] input,
      final int windowSize,
      final int minimumMatch,
      final int maximumMatch,
      final int chainLimit) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    if (windowSize < 1 || minimumMatch < 1 || maximumMatch < minimumMatch || chainLimit < 1) {
      throw new IllegalArgumentException("Invalid LZ77 match finder parameters.");
    }
    this.input = input;
    this.windowSize = windowSize;
    this.minimumMatch = minimumMatch;
    this.maximumMatch = maximumMatch;
    this.chainLimit = chainLimit;
    Arrays.fill(head, -1);
    previous = new int[input.length];
  }

  public Lz77MatchFinder(
      final byte[] input, final int windowSize, final int minimumMatch, final int maximumMatch) {
    this(input, windowSize, minimumMatch, maximumMatch, 64);
  }

  public Match findLongestMatch(final int position) {
    if (position < 0 || position >= input.length) {
      throw new IllegalArgumentException("Position out of range: " + position);
    }
    if (position + 3 > input.length) return Match.NONE;
    final int maximumLength = Math.min(maximumMatch, input.length - position);
    int bestLength = 0;
    int bestDistance = 0;
    int candidate = head[hash(position)];
    int chain = 0;
    while (candidate >= 0 && chain < chainLimit) {
      if (candidate < position && position - candidate <= windowSize) {
        if (input[candidate + bestLength] == input[position + bestLength]) {
          int length = 0;
          while (length < maximumLength && input[candidate + length] == input[position + length]) {
            length++;
          }
          if (length > bestLength) {
            bestLength = length;
            bestDistance = position - candidate;
            if (length == maximumLength) break;
          }
        }
      }
      candidate = previous[candidate];
      chain++;
    }
    return bestLength >= minimumMatch ? new Match(bestLength, bestDistance) : Match.NONE;
  }

  public void insert(final int position) {
    if (position < 0 || position >= input.length) {
      throw new IllegalArgumentException("Position out of range: " + position);
    }
    if (position + 3 > input.length) return;
    final int hash = hash(position);
    previous[position] = head[hash];
    head[hash] = position;
  }

  private int hash(final int position) {
    final int value =
        ((input[position] & 0xFF) << 16)
            | ((input[position + 1] & 0xFF) << 8)
            | (input[position + 2] & 0xFF);
    return (value * HASH_MULTIPLIER) >>> (32 - HASH_BITS);
  }
}

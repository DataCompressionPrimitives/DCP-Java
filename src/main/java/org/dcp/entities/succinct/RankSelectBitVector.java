/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.succinct;

/** Bit vector with rank (1s before a position) and select (position of the k-th 1 or 0). */
public final class RankSelectBitVector {

  private final int length;
  private final long[] words;
  private final int[] wordRanks;

  public RankSelectBitVector(final boolean[] bits) {
    if (bits == null) throw new IllegalArgumentException("Bits must not be null.");
    this.length = bits.length;
    this.words = new long[(length + 63) / 64];
    this.wordRanks = new int[words.length + 1];
    for (int index = 0; index < length; index++) {
      if (bits[index]) words[index >>> 6] |= 1L << (index & 63);
    }
    for (int word = 0; word < words.length; word++) {
      wordRanks[word + 1] = wordRanks[word] + Long.bitCount(words[word]);
    }
  }

  public int length() {
    return length;
  }

  public int cardinality() {
    return wordRanks[words.length];
  }

  public boolean get(final int index) {
    validateIndex(index);
    return (words[index >>> 6] & (1L << (index & 63))) != 0;
  }

  public int rank1(final int position) {
    validatePosition(position);
    if (position == 0) return 0;
    final int word = (position - 1) >>> 6;
    final int used = position - (word << 6);
    final long mask = used == 64 ? -1L : (1L << used) - 1L;
    return wordRanks[word] + Long.bitCount(words[word] & mask);
  }

  public int rank0(final int position) {
    return position - rank1(position);
  }

  public int select1(final int occurrence) {
    return select(true, occurrence);
  }

  public int select0(final int occurrence) {
    return select(false, occurrence);
  }

  private int select(final boolean one, final int occurrence) {
    final int total = one ? rank1(length) : rank0(length);
    if (occurrence < 1 || occurrence > total) {
      throw new IllegalArgumentException(
          String.format("Select occurrence out of range: %d Total: %d", occurrence, total));
    }
    int low = 0;
    int high = words.length - 1;
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (countUpToWord(one, middle) >= occurrence) {
        high = middle;
      } else {
        low = middle + 1;
      }
    }
    final int wordIndex = low;
    int remaining = occurrence - countUpToWord(one, wordIndex - 1);
    long word = one ? words[wordIndex] : ~words[wordIndex];
    if (!one && wordIndex == words.length - 1 && (length & 63) != 0) {
      word &= (1L << (length & 63)) - 1L;
    }
    for (int count = 1; count < remaining; count++) {
      word &= word - 1L;
    }
    return (wordIndex << 6) + Long.numberOfTrailingZeros(word);
  }

  private int countUpToWord(final boolean one, final int wordIndex) {
    if (wordIndex < 0) return 0;
    final int ones = wordRanks[wordIndex + 1];
    final int bits = Math.min(length, (wordIndex + 1) << 6);
    return one ? ones : bits - ones;
  }

  private void validateIndex(final int index) {
    if (index < 0 || index >= length) {
      throw new IndexOutOfBoundsException(String.format("Index out of range: %d", index));
    }
  }

  private void validatePosition(final int position) {
    if (position < 0 || position > length) {
      throw new IndexOutOfBoundsException(String.format("Position out of range: %d", position));
    }
  }
}

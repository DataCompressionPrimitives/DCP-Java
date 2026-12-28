/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.succinct;

/** Wavelet tree over non-negative integers with access, rank and range-count queries. */
public final class WaveletTree {

  private static final class Node {
    final int low;
    final int high;
    final RankSelectBitVector bits;
    final Node zero;
    final Node one;

    Node(
        final int low,
        final int high,
        final RankSelectBitVector bits,
        final Node zero,
        final Node one) {
      this.low = low;
      this.high = high;
      this.bits = bits;
      this.zero = zero;
      this.one = one;
    }

    boolean isLeaf() {
      return low == high;
    }
  }

  private final int length;
  private final int maxValue;
  private final Node root;

  public WaveletTree(final int[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    this.length = values.length;
    int maximum = 0;
    for (final int value : values) {
      if (value < 0) {
        throw new IllegalArgumentException(String.format("Negative wavelet value: %d", value));
      }
      maximum = Math.max(maximum, value);
    }
    this.maxValue = maximum;
    this.root = length == 0 ? null : build(values, 0, maximum);
  }

  public int size() {
    return length;
  }

  public int maxValue() {
    return maxValue;
  }

  public int access(final int index) {
    if (index < 0 || index >= length) {
      throw new IndexOutOfBoundsException(String.format("Access index out of range: %d", index));
    }
    Node node = root;
    int position = index;
    while (!node.isLeaf()) {
      final boolean one = node.bits.get(position);
      if (one) {
        position = node.bits.rank1(position);
        node = node.one;
      } else {
        position = node.bits.rank0(position);
        node = node.zero;
      }
    }
    return node.low;
  }

  /** Counts occurrences of {@code value} in values[0..position). */
  public int rank(final int value, final int position) {
    if (position < 0 || position > length) {
      throw new IndexOutOfBoundsException(
          String.format("Rank position out of range: %d", position));
    }
    if (root == null || value < root.low || value > root.high) return 0;
    Node node = root;
    int currentPosition = position;
    while (!node.isLeaf()) {
      final int middle = node.low + (node.high - node.low) / 2;
      if (value <= middle) {
        currentPosition = node.bits.rank0(currentPosition);
        node = node.zero;
      } else {
        currentPosition = node.bits.rank1(currentPosition);
        node = node.one;
      }
      if (node == null) return 0;
    }
    return currentPosition;
  }

  public int rangeCount(final int value, final int left, final int right) {
    return rank(value, right) - rank(value, left);
  }

  private static Node build(final int[] values, final int low, final int high) {
    if (low == high) return new Node(low, high, null, null, null);
    final int middle = low + (high - low) / 2;
    final boolean[] bits = new boolean[values.length];
    int zeros = 0;
    for (int index = 0; index < values.length; index++) {
      bits[index] = values[index] > middle;
      if (!bits[index]) zeros++;
    }
    final int[] zeroValues = new int[zeros];
    final int[] oneValues = new int[values.length - zeros];
    int zeroPosition = 0;
    int onePosition = 0;
    for (final int value : values) {
      if (value > middle) {
        oneValues[onePosition++] = value;
      } else {
        zeroValues[zeroPosition++] = value;
      }
    }
    final Node zero = zeros == 0 ? null : build(zeroValues, low, middle);
    final Node one = oneValues.length == 0 ? null : build(oneValues, middle + 1, high);
    return new Node(low, high, new RankSelectBitVector(bits), zero, one);
  }
}

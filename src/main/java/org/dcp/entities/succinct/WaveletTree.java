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

  /**
   * Counts values in {@code [lowInclusive, highInclusive]} over positions {@code [left, right)}.
   */
  public int rangeCount(
      final int lowInclusive, final int highInclusive, final int left, final int right) {
    if (lowInclusive > highInclusive) {
      throw new IllegalArgumentException("Range low must not exceed high.");
    }
    validateRange(left, right);
    if (root == null || highInclusive < 0 || lowInclusive > maxValue) return 0;
    return countLessOrEqual(root, highInclusive, left, right)
        - countLessOrEqual(root, lowInclusive - 1, left, right);
  }

  /** Returns the 0-based {@code k}-th smallest value over positions {@code [left, right)}. */
  public int quantile(final int left, final int right, final int k) {
    validateRange(left, right);
    if (root == null || k < 0 || k >= right - left) {
      throw new IllegalArgumentException(
          String.format("Quantile k out of range: %d Range size: %d", k, right - left));
    }
    Node node = root;
    int currentLeft = left;
    int currentRight = right;
    int remaining = k;
    while (!node.isLeaf()) {
      final int zeroLeft = node.bits.rank0(currentLeft);
      final int zeroRight = node.bits.rank0(currentRight);
      final int zeroCount = zeroRight - zeroLeft;
      if (remaining < zeroCount) {
        currentLeft = zeroLeft;
        currentRight = zeroRight;
        node = node.zero;
      } else {
        remaining -= zeroCount;
        currentLeft = node.bits.rank1(currentLeft);
        currentRight = node.bits.rank1(currentRight);
        node = node.one;
      }
    }
    return node.low;
  }

  private static int countLessOrEqual(
      final Node node, final int value, final int left, final int right) {
    if (node == null || left >= right || value < node.low) return 0;
    if (node.high <= value) return right - left;
    if (node.isLeaf()) return node.low <= value ? right - left : 0;
    final int zeroLeft = node.bits.rank0(left);
    final int zeroRight = node.bits.rank0(right);
    final int oneLeft = node.bits.rank1(left);
    final int oneRight = node.bits.rank1(right);
    return countLessOrEqual(node.zero, value, zeroLeft, zeroRight)
        + countLessOrEqual(node.one, value, oneLeft, oneRight);
  }

  private void validateRange(final int left, final int right) {
    if (left < 0 || right < left || right > length) {
      throw new IndexOutOfBoundsException(
          String.format("Range out of bounds. Left: %d Right: %d Length: %d", left, right, length));
    }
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

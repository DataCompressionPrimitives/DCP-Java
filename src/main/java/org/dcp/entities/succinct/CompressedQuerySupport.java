/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.succinct;

import org.dcp.entities.codes.RoaringBitmap;

/**
 * Query helpers over compact data structures for range counts, quantiles and equality filters.
 *
 * <p>Wavelet tree and rank/select queries use the succinct structures directly. Roaring bitmap
 * range queries use its sorted value view. All methods validate their ranges and are stateless.
 */
public final class CompressedQuerySupport {

  private CompressedQuerySupport() {}

  public static int rangeCount(
      final WaveletTree tree,
      final int lowInclusive,
      final int highInclusive,
      final int left,
      final int right) {
    if (tree == null) throw new IllegalArgumentException("Wavelet tree must not be null.");
    return tree.rangeCount(lowInclusive, highInclusive, left, right);
  }

  public static int quantile(final WaveletTree tree, final int left, final int right, final int k) {
    if (tree == null) throw new IllegalArgumentException("Wavelet tree must not be null.");
    return tree.quantile(left, right, k);
  }

  public static int equalityCount(
      final WaveletTree tree, final int value, final int left, final int right) {
    if (tree == null) throw new IllegalArgumentException("Wavelet tree must not be null.");
    if (left < 0 || right < left || right > tree.size()) {
      throw new IndexOutOfBoundsException("Wavelet query range is out of bounds.");
    }
    return tree.rangeCount(value, left, right);
  }

  public static int[] equalityFilter(final WaveletTree tree, final int value) {
    if (tree == null) throw new IllegalArgumentException("Wavelet tree must not be null.");
    final int matches = equalityCount(tree, value, 0, tree.size());
    final int[] positions = new int[matches];
    int position = 0;
    for (int index = 0; index < tree.size(); index++) {
      if (tree.access(index) == value) {
        positions[position++] = index;
      }
    }
    return positions;
  }

  public static int rangeCountOnes(
      final RankSelectBitVector vector, final int left, final int right) {
    if (vector == null) throw new IllegalArgumentException("Bit vector must not be null.");
    if (left < 0 || right < left || right > vector.length()) {
      throw new IndexOutOfBoundsException("Bit vector range is out of bounds.");
    }
    return vector.rank1(right) - vector.rank1(left);
  }

  public static int rangeCountZeros(
      final RankSelectBitVector vector, final int left, final int right) {
    if (vector == null) throw new IllegalArgumentException("Bit vector must not be null.");
    if (left < 0 || right < left || right > vector.length()) {
      throw new IndexOutOfBoundsException("Bit vector range is out of bounds.");
    }
    return vector.rank0(right) - vector.rank0(left);
  }

  public static int[] equalityFilter(final RankSelectBitVector vector, final boolean bit) {
    if (vector == null) throw new IllegalArgumentException("Bit vector must not be null.");
    final int count = bit ? vector.cardinality() : vector.length() - vector.cardinality();
    final int[] positions = new int[count];
    for (int occurrence = 1; occurrence <= count; occurrence++) {
      positions[occurrence - 1] = bit ? vector.select1(occurrence) : vector.select0(occurrence);
    }
    return positions;
  }

  public static int rangeCount(
      final RoaringBitmap bitmap, final int lowInclusive, final int highInclusive) {
    if (bitmap == null) throw new IllegalArgumentException("Roaring bitmap must not be null.");
    if (lowInclusive > highInclusive) {
      throw new IllegalArgumentException("Range low must not exceed high.");
    }
    final int[] values = bitmap.toArray();
    return upperBound(values, highInclusive) - lowerBound(values, lowInclusive);
  }

  public static int quantile(final RoaringBitmap bitmap, final int k) {
    if (bitmap == null) throw new IllegalArgumentException("Roaring bitmap must not be null.");
    final int[] values = bitmap.toArray();
    if (k < 0 || k >= values.length) {
      throw new IllegalArgumentException(
          String.format("Bitmap quantile out of range: %d Size: %d", k, values.length));
    }
    return values[k];
  }

  public static boolean contains(final RoaringBitmap bitmap, final int value) {
    if (bitmap == null) throw new IllegalArgumentException("Roaring bitmap must not be null.");
    return bitmap.contains(value);
  }

  private static int lowerBound(final int[] values, final int target) {
    int low = 0;
    int high = values.length;
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (values[middle] < target) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }

  private static int upperBound(final int[] values, final int target) {
    int low = 0;
    int high = values.length;
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (values[middle] <= target) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }
}

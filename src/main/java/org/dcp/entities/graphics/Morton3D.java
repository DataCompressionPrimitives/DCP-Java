/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/**
 * 3D Morton (Z-order) encoding, decoding and stable index sorting for non-negative 21-bit
 * coordinates.
 */
public final class Morton3D {

  public static final int BITS_PER_COORDINATE = 21;
  private static final int MAXIMUM_COORDINATE = (1 << BITS_PER_COORDINATE) - 1;

  private Morton3D() {}

  public static long encode(final int x, final int y, final int z) {
    validateCoordinate(x);
    validateCoordinate(y);
    validateCoordinate(z);
    long code = 0L;
    for (int bit = 0; bit < BITS_PER_COORDINATE; bit++) {
      final int shift = bit * 3;
      code |= ((long) ((x >>> bit) & 1)) << shift;
      code |= ((long) ((y >>> bit) & 1)) << (shift + 1);
      code |= ((long) ((z >>> bit) & 1)) << (shift + 2);
    }
    return code;
  }

  public static int[] decode(final long code) {
    if (code < 0L) {
      throw new IllegalArgumentException("Morton code must be non-negative.");
    }
    final int[] coordinates = new int[3];
    for (int bit = 0; bit < BITS_PER_COORDINATE; bit++) {
      final int shift = bit * 3;
      coordinates[0] |= (int) ((code >>> shift) & 1L) << bit;
      coordinates[1] |= (int) ((code >>> (shift + 1)) & 1L) << bit;
      coordinates[2] |= (int) ((code >>> (shift + 2)) & 1L) << bit;
    }
    return coordinates;
  }

  /** Returns indices sorted by Morton code (stable on equal codes) without mutating the inputs. */
  public static int[] sortOrder(final int[] x, final int[] y, final int[] z) {
    if (x == null || y == null || z == null) {
      throw new IllegalArgumentException("Coordinate arrays must not be null.");
    }
    if (x.length != y.length || x.length != z.length) {
      throw new IllegalArgumentException("Coordinate arrays must have equal lengths.");
    }
    final int length = x.length;
    final int[] order = new int[length];
    final long[] keys = new long[length];
    for (int index = 0; index < length; index++) {
      order[index] = index;
      keys[index] = encode(x[index], y[index], z[index]);
    }
    mergeSort(order, keys, new int[length], new long[length], 0, length);
    return order;
  }

  private static void mergeSort(
      final int[] order,
      final long[] keys,
      final int[] tempOrder,
      final long[] tempKeys,
      final int start,
      final int end) {
    if (end - start < 2) return;
    final int middle = (start + end) >>> 1;
    mergeSort(order, keys, tempOrder, tempKeys, start, middle);
    mergeSort(order, keys, tempOrder, tempKeys, middle, end);
    int left = start;
    int right = middle;
    int write = start;
    while (left < middle && right < end) {
      if (keys[left] <= keys[right]) {
        tempOrder[write] = order[left];
        tempKeys[write++] = keys[left++];
      } else {
        tempOrder[write] = order[right];
        tempKeys[write++] = keys[right++];
      }
    }
    while (left < middle) {
      tempOrder[write] = order[left];
      tempKeys[write++] = keys[left++];
    }
    while (right < end) {
      tempOrder[write] = order[right];
      tempKeys[write++] = keys[right++];
    }
    System.arraycopy(tempOrder, start, order, start, end - start);
    System.arraycopy(tempKeys, start, keys, start, end - start);
  }

  private static void validateCoordinate(final int coordinate) {
    if (coordinate < 0 || coordinate > MAXIMUM_COORDINATE) {
      throw new IllegalArgumentException(
          String.format("Morton coordinate out of range 0-%d: %d", MAXIMUM_COORDINATE, coordinate));
    }
  }
}

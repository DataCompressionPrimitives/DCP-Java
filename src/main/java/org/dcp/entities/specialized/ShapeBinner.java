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
package org.dcp.entities.specialized;

/** Bins shape sizes or scalar measurements into fixed-width histogram bins. */
public final class ShapeBinner {

  private ShapeBinner() {}

  public static int[] bin(
      final int[] values, final int minimum, final int maximum, final int binCount) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (binCount < 1) {
      throw new IllegalArgumentException(String.format("Bin count must be >= 1: %d", binCount));
    }
    if (maximum < minimum) {
      throw new IllegalArgumentException("Maximum must be >= minimum.");
    }
    final long range = (long) maximum - minimum + 1L;
    final int[] histogram = new int[binCount];
    for (final int value : values) {
      int clamped = Math.max(minimum, Math.min(maximum, value));
      int binIndex = (int) (((long) clamped - minimum) * binCount / range);
      if (binIndex >= binCount) binIndex = binCount - 1;
      histogram[binIndex]++;
    }
    return histogram;
  }
}

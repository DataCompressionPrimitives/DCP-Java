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
package org.dcp.entities.iterator;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Strided permutation ("slurm") iterator over the index range {@code [0, size)}.
 *
 * <p>Visits indices by repeatedly adding a stride that is coprime to {@code size}, wrapping around
 * the range, so every index is visited exactly once. With the default stride the permutation
 * spreads nearby indices apart for locality and compression experiments.
 */
public class SlurmIterator implements Iterator<Integer> {

  private final int size;
  private final int stride;
  private int count = 0;
  private int current = 0;

  public SlurmIterator(final int size) {
    this(size, defaultStride(size));
  }

  public SlurmIterator(final int size, final int stride) {
    if (size < 0) {
      throw new IllegalArgumentException(String.format("Size cannot be negative. Size: %d", size));
    }
    if (size > 0 && (stride < 1 || gcd(size, stride) != 1)) {
      throw new IllegalArgumentException(
          String.format(
              "Stride must be positive and coprime to size. Size: %d Stride: %d", size, stride));
    }
    this.size = size;
    this.stride = stride;
  }

  private static int defaultStride(final int size) {
    if (size <= 1) return 1;
    int candidate = Math.max(1, size / 2);
    while (gcd(size, candidate) != 1) {
      candidate++;
    }
    return candidate;
  }

  private static int gcd(final int first, final int second) {
    int a = Math.abs(first);
    int b = Math.abs(second);
    while (b != 0) {
      final int remainder = a % b;
      a = b;
      b = remainder;
    }
    return a;
  }

  @Override
  public boolean hasNext() {
    return count < size;
  }

  @Override
  public Integer next() {
    if (!hasNext()) {
      throw new NoSuchElementException("Slurm iterator exhausted.");
    }
    final int value = current;
    current = (current + stride) % size;
    count++;
    return value;
  }
}

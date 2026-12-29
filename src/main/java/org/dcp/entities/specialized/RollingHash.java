/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Polynomial rolling hash over fixed-size byte windows. */
public final class RollingHash {

  private final int windowSize;
  private final long base;
  private final long basePower;
  private long hash = 0L;

  public RollingHash(final int windowSize, final long base) {
    if (windowSize < 1) {
      throw new IllegalArgumentException("Window size must be positive: " + windowSize);
    }
    if (base <= 1L) {
      throw new IllegalArgumentException("Hash base must be greater than one: " + base);
    }
    this.windowSize = windowSize;
    this.base = base;
    long power = 1L;
    for (int index = 0; index < windowSize - 1; index++) power *= base;
    this.basePower = power;
  }

  public int windowSize() {
    return windowSize;
  }

  public long value() {
    return hash;
  }

  public void reset() {
    hash = 0L;
  }

  public long append(final byte value) {
    hash = hash * base + (value & 0xFFL);
    return hash;
  }

  public long slide(final byte outgoing, final byte incoming) {
    hash = (hash - (outgoing & 0xFFL) * basePower) * base + (incoming & 0xFFL);
    return hash;
  }
}

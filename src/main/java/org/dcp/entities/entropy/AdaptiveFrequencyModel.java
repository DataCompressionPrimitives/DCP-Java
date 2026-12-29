/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.entropy;

/** Shared adaptive order-0 frequency model initialized uniformly over byte symbols. */
public final class AdaptiveFrequencyModel {

  public static final int SYMBOL_COUNT = 256;
  private static final int RESCALE_THRESHOLD = 1 << 15;

  private final int[] frequencies = new int[SYMBOL_COUNT];
  private long total = 0;

  public AdaptiveFrequencyModel() {
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
      frequencies[symbol] = 1;
      total += frequencies[symbol];
    }
  }

  public long total() {
    return total;
  }

  public int frequency(final int symbol) {
    return frequencies[symbol];
  }

  public long cumulative(final int symbol) {
    long cumulative = 0;
    for (int index = 0; index < symbol; index++) {
      cumulative += frequencies[index];
    }
    return cumulative;
  }

  public int symbolForValue(final long value) {
    long cumulative = 0;
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
      final long next = cumulative + frequencies[symbol];
      if (value < next) return symbol;
      cumulative = next;
    }
    throw new IllegalArgumentException(
        String.format("Adaptive model value out of range. Value: %d", value));
  }

  public void update(final int symbol) {
    frequencies[symbol]++;
    total++;
    if (total >= RESCALE_THRESHOLD) {
      total = 0;
      for (int index = 0; index < SYMBOL_COUNT; index++) {
        frequencies[index] = (frequencies[index] + 1) >>> 1;
        total += frequencies[index];
      }
    }
  }
}

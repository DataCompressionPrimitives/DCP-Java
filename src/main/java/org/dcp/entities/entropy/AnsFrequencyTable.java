/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.entropy;

import java.util.ArrayList;
import java.util.List;

/** Shared normalized ANS frequency table and cumulative table helpers. */
public final class AnsFrequencyTable {

  public static final int SYMBOL_COUNT = 256;
  public static final int SCALE_BITS = 12;
  public static final int TOTAL_FREQUENCY = 1 << SCALE_BITS;

  private AnsFrequencyTable() {}

  public static int[] normalize(final long[] counts, final int totalCount) {
    final int[] frequencies = new int[SYMBOL_COUNT];
    final List<Integer> presentSymbols = new ArrayList<>();
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
      if (counts[symbol] > 0) presentSymbols.add(symbol);
    }
    if (presentSymbols.size() == 1) {
      frequencies[presentSymbols.get(0)] = TOTAL_FREQUENCY;
      return frequencies;
    }
    int sum = 0;
    for (final int symbol : presentSymbols) {
      final long quotient = (counts[symbol] * TOTAL_FREQUENCY) / totalCount;
      frequencies[symbol] = (int) Math.max(1L, quotient);
      sum += frequencies[symbol];
    }
    while (sum < TOTAL_FREQUENCY) {
      int bestSymbol = presentSymbols.get(0);
      for (final int symbol : presentSymbols) {
        if (counts[symbol] > counts[bestSymbol]
            || (counts[symbol] == counts[bestSymbol] && symbol < bestSymbol)) {
          bestSymbol = symbol;
        }
      }
      frequencies[bestSymbol]++;
      sum++;
    }
    while (sum > TOTAL_FREQUENCY) {
      int bestSymbol = -1;
      for (final int symbol : presentSymbols) {
        if (frequencies[symbol] > 1
            && (bestSymbol == -1
                || frequencies[symbol] > frequencies[bestSymbol]
                || (frequencies[symbol] == frequencies[bestSymbol] && symbol < bestSymbol))) {
          bestSymbol = symbol;
        }
      }
      if (bestSymbol == -1) {
        throw new IllegalStateException("Unable to normalize ANS frequencies.");
      }
      frequencies[bestSymbol]--;
      sum--;
    }
    return frequencies;
  }

  public static int[] cumulative(final int[] frequencies) {
    final int[] cumulative = new int[SYMBOL_COUNT];
    int sum = 0;
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
      cumulative[symbol] = sum;
      sum += frequencies[symbol];
    }
    return cumulative;
  }
}

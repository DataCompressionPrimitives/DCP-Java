/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.util;

/**
 * Shared SplitMix64 mixing helpers for deterministic, seed-controlled algorithms.
 *
 * <p>Keeping the mixer in one place lets sketches, grain generators and fountain coders produce
 * stable pseudo-random streams without duplicating the bit-mixing constants.
 */
public final class Mix64Util {

  public static final long GAMMA = 0x9E3779B97F4A7C15L;

  private Mix64Util() {}

  public static long mix(long value) {
    value += GAMMA;
    value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
    value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
    return value ^ (value >>> 31);
  }

  public static double unitDouble(final long state) {
    return (state >>> 11) * 0x1.0p-53;
  }

  public static int boundedInt(final long state, final int bound) {
    if (bound <= 0) {
      throw new IllegalArgumentException("Bound must be positive.");
    }
    return (int) Long.remainderUnsigned(state, bound);
  }
}

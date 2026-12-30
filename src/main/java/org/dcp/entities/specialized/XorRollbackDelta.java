/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** XOR rollback-state deltas for fixed-size game state snapshots. */
public final class XorRollbackDelta {

  private XorRollbackDelta() {}

  public static byte[] delta(final byte[] base, final byte[] current) {
    validate(base, current);
    final byte[] delta = new byte[base.length];
    for (int index = 0; index < base.length; index++) {
      delta[index] = (byte) (base[index] ^ current[index]);
    }
    return delta;
  }

  public static byte[] apply(final byte[] base, final byte[] delta) {
    return delta(base, delta);
  }

  private static void validate(final byte[] base, final byte[] other) {
    if (base == null || other == null) {
      throw new IllegalArgumentException("State arrays must not be null.");
    }
    if (base.length != other.length) {
      throw new IllegalArgumentException("Rollback state arrays must have equal lengths.");
    }
  }
}

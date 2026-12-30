/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/** XOR mip-level deltas for virtual-texture pages. */
public final class VirtualTextureMipDelta {

  private VirtualTextureMipDelta() {}

  public static byte[] delta(final byte[] parentMip, final byte[] childMip) {
    validate(parentMip, childMip);
    final byte[] delta = new byte[parentMip.length];
    for (int index = 0; index < parentMip.length; index++) {
      delta[index] = (byte) (parentMip[index] ^ childMip[index]);
    }
    return delta;
  }

  public static byte[] apply(final byte[] parentMip, final byte[] delta) {
    return delta(parentMip, delta);
  }

  private static void validate(final byte[] first, final byte[] second) {
    if (first == null || second == null) {
      throw new IllegalArgumentException("Mip arrays must not be null.");
    }
    if (first.length != second.length) {
      throw new IllegalArgumentException("Mip arrays must have equal lengths.");
    }
  }
}

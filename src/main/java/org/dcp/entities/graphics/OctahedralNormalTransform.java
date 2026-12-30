/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

import org.dcp.entities.transform.BitStreamTransform;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Streaming transform from 32-bit float unit normals to packed octahedral coordinates.
 *
 * <p>The hint is the number of normals as a {@code Long}. Each input normal occupies three
 * big-endian floats (12 bytes); each packed normal occupies a big-endian 32-bit integer. Memory use
 * is constant during forward and inverse processing.
 */
public final class OctahedralNormalTransform implements BitStreamTransform<Long> {

  private final int bitsPerComponent;

  public OctahedralNormalTransform() {
    this(OctahedralNormal.DEFAULT_BITS);
  }

  public OctahedralNormalTransform(final int bitsPerComponent) {
    if (bitsPerComponent < OctahedralNormal.MINIMUM_BITS
        || bitsPerComponent > OctahedralNormal.MAXIMUM_BITS) {
      throw new IllegalArgumentException(
          "Octahedral bits must be in range "
              + OctahedralNormal.MINIMUM_BITS
              + "-"
              + OctahedralNormal.MAXIMUM_BITS
              + ": "
              + bitsPerComponent);
    }
    this.bitsPerComponent = bitsPerComponent;
  }

  public int bitsPerComponent() {
    return bitsPerComponent;
  }

  @Override
  public void forward(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final long count = SmallestThreeQuaternionTransform.checkedCount(hint, output, input);
    for (long index = 0; index < count; index++) {
      final float x = SmallestThreeQuaternionTransform.readFloat(input);
      final float y = SmallestThreeQuaternionTransform.readFloat(input);
      final float z = SmallestThreeQuaternionTransform.readFloat(input);
      SmallestThreeQuaternionTransform.writeInt(
          output, OctahedralNormal.pack(x, y, z, bitsPerComponent));
    }
  }

  @Override
  public void inverse(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final long count = SmallestThreeQuaternionTransform.checkedCount(hint, output, input);
    for (long index = 0; index < count; index++) {
      final float[] normal =
          OctahedralNormal.unpack(
              SmallestThreeQuaternionTransform.readInt(input), bitsPerComponent);
      for (final float component : normal) {
        SmallestThreeQuaternionTransform.writeFloat(output, component);
      }
    }
  }
}

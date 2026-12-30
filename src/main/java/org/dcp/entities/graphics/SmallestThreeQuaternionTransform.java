/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

import org.dcp.entities.Constants;
import org.dcp.entities.transform.BitStreamTransform;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Streaming transform from 32-bit float quaternions to smallest-three packed 32-bit values.
 *
 * <p>The hint is the number of quaternions as a {@code Long}. Each input quaternion occupies four
 * big-endian floats (16 bytes); each packed quaternion occupies four big-endian bytes. Memory use
 * is constant during forward and inverse processing.
 */
public final class SmallestThreeQuaternionTransform implements BitStreamTransform<Long> {

  public SmallestThreeQuaternionTransform() {}

  @Override
  public void forward(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final long count = checkedCount(hint, output, input);
    for (long index = 0; index < count; index++) {
      final float x = readFloat(input);
      final float y = readFloat(input);
      final float z = readFloat(input);
      final float w = readFloat(input);
      writeInt(output, SmallestThreeQuaternion.pack(x, y, z, w));
    }
  }

  @Override
  public void inverse(final BitOutputStream output, final BitInputStream input, final Long hint) {
    final long count = checkedCount(hint, output, input);
    for (long index = 0; index < count; index++) {
      final float[] quaternion = SmallestThreeQuaternion.unpack(readInt(input));
      for (final float component : quaternion) {
        writeFloat(output, component);
      }
    }
  }

  static long checkedCount(
      final Long hint, final BitOutputStream output, final BitInputStream input) {
    if (output == null || input == null) {
      throw new IllegalArgumentException("Output and input streams must not be null.");
    }
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Transform count hint must be non-negative.");
    }
    return hint;
  }

  static float readFloat(final BitInputStream input) {
    return Float.intBitsToFloat(readInt(input));
  }

  static void writeFloat(final BitOutputStream output, final float value) {
    writeInt(output, Float.floatToRawIntBits(value));
  }

  static int readInt(final BitInputStream input) {
    int value = 0;
    for (int index = 0; index < Constants.BYTES_IN_AN_INT; index++) {
      value = (value << Constants.BITS_IN_A_BYTE) | (input.readByte() & 0xFF);
    }
    return value;
  }

  static void writeInt(final BitOutputStream output, final int value) {
    for (int index = 0; index < Constants.BYTES_IN_AN_INT; index++) {
      output.writeByte(
          (value >>> (Constants.BITS_IN_A_BYTE * (Constants.BYTES_IN_AN_INT - 1 - index))) & 0xFF);
    }
  }
}

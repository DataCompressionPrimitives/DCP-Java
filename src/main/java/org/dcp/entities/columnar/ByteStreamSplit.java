/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.columnar;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Byte Stream Split (Parquet/Arrow style) for IEEE-754 32-bit and 64-bit values. */
public final class ByteStreamSplit {

  private ByteStreamSplit() {}

  public static void writeFloats(final BitOutputStream output, final float[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    new UnsignedInteger(values.length, 32).writeTo(output);
    for (int lane = 0; lane < 4; lane++) {
      for (final float value : values) {
        output.writeByte((Float.floatToRawIntBits(value) >>> (lane * 8)) & 0xFF);
      }
    }
  }

  public static float[] readFloats(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) new UnsignedInteger(32).readFrom(input).value();
    if (count < 0) throw new IllegalArgumentException("Invalid byte-stream-split count.");
    final byte[] raw = new byte[count * 4];
    for (int lane = 0; lane < 4; lane++) {
      for (int index = 0; index < count; index++) {
        raw[index * 4 + lane] = (byte) input.readByte();
      }
    }
    final float[] values = new float[count];
    for (int index = 0; index < count; index++) {
      final int bits =
          (raw[index * 4] & 0xFF)
              | ((raw[index * 4 + 1] & 0xFF) << 8)
              | ((raw[index * 4 + 2] & 0xFF) << 16)
              | ((raw[index * 4 + 3] & 0xFF) << 24);
      values[index] = Float.intBitsToFloat(bits);
    }
    return values;
  }

  public static void writeDoubles(final BitOutputStream output, final double[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    new UnsignedInteger(values.length, 32).writeTo(output);
    for (int lane = 0; lane < 8; lane++) {
      for (final double value : values) {
        output.writeByte((int) ((Double.doubleToRawLongBits(value) >>> (lane * 8)) & 0xFF));
      }
    }
  }

  public static double[] readDoubles(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) new UnsignedInteger(32).readFrom(input).value();
    if (count < 0) throw new IllegalArgumentException("Invalid byte-stream-split count.");
    final byte[] raw = new byte[count * 8];
    for (int lane = 0; lane < 8; lane++) {
      for (int index = 0; index < count; index++) {
        raw[index * 8 + lane] = (byte) input.readByte();
      }
    }
    final double[] values = new double[count];
    for (int index = 0; index < count; index++) {
      long bits = 0L;
      for (int lane = 0; lane < 8; lane++) {
        bits |= (long) (raw[index * 8 + lane] & 0xFF) << (lane * 8);
      }
      values[index] = Double.longBitsToDouble(bits);
    }
    return values;
  }
}

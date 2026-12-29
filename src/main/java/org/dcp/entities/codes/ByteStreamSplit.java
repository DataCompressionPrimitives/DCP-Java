/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.Constants;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Byte Stream Split (Parquet/Arrow style) for IEEE-754 32-bit and 64-bit values. */
public final class ByteStreamSplit {

  private ByteStreamSplit() {}

  public static void writeFloats(final BitOutputStream output, final float[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    for (int lane = 0; lane < Constants.BYTES_IN_AN_INT; lane++) {
      for (final float value : values) {
        output.writeByte(
            (Float.floatToRawIntBits(value) >>> (lane * Constants.BITS_IN_A_BYTE))
                & Constants.MAXIMUM_SYMBOL_VALUE);
      }
    }
  }

  public static float[] readFloats(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0) throw new IllegalArgumentException("Invalid byte-stream-split count.");
    final float[] values = new float[count];
    for (int lane = 0; lane < Constants.BYTES_IN_AN_INT; lane++) {
      final int shift = lane * Constants.BITS_IN_A_BYTE;
      for (int index = 0; index < count; index++) {
        final int bits =
            Float.floatToRawIntBits(values[index])
                | ((input.readByte() & Constants.MAXIMUM_SYMBOL_VALUE) << shift);
        values[index] = Float.intBitsToFloat(bits);
      }
    }
    return values;
  }

  public static void writeDoubles(final BitOutputStream output, final double[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    for (int lane = 0; lane < Constants.BYTES_IN_A_LONG; lane++) {
      for (final double value : values) {
        output.writeByte(
            (int)
                ((Double.doubleToRawLongBits(value) >>> (lane * Constants.BITS_IN_A_BYTE))
                    & Constants.MAXIMUM_SYMBOL_VALUE));
      }
    }
  }

  public static double[] readDoubles(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0) throw new IllegalArgumentException("Invalid byte-stream-split count.");
    final double[] values = new double[count];
    for (int lane = 0; lane < Constants.BYTES_IN_A_LONG; lane++) {
      final int shift = lane * Constants.BITS_IN_A_BYTE;
      for (int index = 0; index < count; index++) {
        final long bits =
            Double.doubleToRawLongBits(values[index])
                | ((long) (input.readByte() & Constants.MAXIMUM_SYMBOL_VALUE) << shift);
        values[index] = Double.longBitsToDouble(bits);
      }
    }
    return values;
  }
}

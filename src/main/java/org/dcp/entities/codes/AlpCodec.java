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
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.ZigZagUtil;

/**
 * Educational Adaptive Lossless floating-Point (ALP) codec.
 *
 * <p>The basic idea from DuckDB/ClickHouse ALP is to choose a decimal exponent so values become
 * exact integers after multiplying by a power of ten. Values that cannot be represented exactly at
 * the chosen exponent fall back to their raw IEEE-754 bits, preserving bit-exact round trips
 * including negative zero, NaN and infinities.
 */
public final class AlpCodec {

  private static final int MAXIMUM_DECIMAL_EXPONENT = 18;

  private AlpCodec() {}

  public static void writeDoubles(final BitOutputStream output, final double[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    final int exponent = chooseExponent(values);
    final double scale = Math.pow(10.0, exponent);
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    BitStreamCodecSupport.writeUnsigned(output, exponent, Constants.BITS_IN_A_BYTE);
    for (final double value : values) {
      final boolean fits = fitsDouble(value, scale);
      output.writeBit(fits ? Bit.TRUE : Bit.FALSE);
      if (fits) {
        final long rounded = Math.round(value * scale);
        BitStreamCodecSupport.writeFixedWidth(
            output, ZigZagUtil.zigzagEncode(rounded), Constants.BITS_IN_A_LONG);
      } else {
        BitStreamCodecSupport.writeFixedWidth(
            output, Double.doubleToRawLongBits(value), Constants.BITS_IN_A_LONG);
      }
    }
  }

  public static double[] readDoubles(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0) throw new IllegalArgumentException("Invalid ALP count.");
    final int exponent = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_A_BYTE);
    if (exponent > MAXIMUM_DECIMAL_EXPONENT) {
      throw new IllegalArgumentException("ALP exponent out of range: " + exponent);
    }
    final double scale = Math.pow(10.0, exponent);
    final double[] values = new double[count];
    for (int index = 0; index < count; index++) {
      if (input.readBit().value()) {
        final long scaled =
            ZigZagUtil.zigzagDecode(
                BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_A_LONG));
        values[index] = (double) scaled / scale;
      } else {
        values[index] =
            Double.longBitsToDouble(
                BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_A_LONG));
      }
    }
    return values;
  }

  public static void writeFloats(final BitOutputStream output, final float[] values) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    final int exponent = chooseExponent(values);
    final double scale = Math.pow(10.0, exponent);
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    BitStreamCodecSupport.writeUnsigned(output, exponent, Constants.BITS_IN_A_BYTE);
    for (final float value : values) {
      final boolean fits = fitsFloat(value, scale);
      output.writeBit(fits ? Bit.TRUE : Bit.FALSE);
      if (fits) {
        final long rounded = Math.round(value * scale);
        BitStreamCodecSupport.writeFixedWidth(
            output, ZigZagUtil.zigzagEncode(rounded), Constants.BITS_IN_A_LONG);
      } else {
        BitStreamCodecSupport.writeFixedWidth(
            output,
            Integer.toUnsignedLong(Float.floatToRawIntBits(value)),
            Constants.BITS_IN_AN_INT);
      }
    }
  }

  public static float[] readFloats(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0) throw new IllegalArgumentException("Invalid ALP count.");
    final int exponent = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_A_BYTE);
    if (exponent > MAXIMUM_DECIMAL_EXPONENT) {
      throw new IllegalArgumentException("ALP exponent out of range: " + exponent);
    }
    final double scale = Math.pow(10.0, exponent);
    final float[] values = new float[count];
    for (int index = 0; index < count; index++) {
      if (input.readBit().value()) {
        final long scaled =
            ZigZagUtil.zigzagDecode(
                BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_A_LONG));
        values[index] = (float) (scaled / scale);
      } else {
        values[index] =
            Float.intBitsToFloat(
                (int) BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_AN_INT));
      }
    }
    return values;
  }

  private static int chooseExponent(final double[] values) {
    int bestExponent = 0;
    int bestFits = -1;
    for (int exponent = 0; exponent <= MAXIMUM_DECIMAL_EXPONENT; exponent++) {
      final double scale = Math.pow(10.0, exponent);
      int fits = 0;
      for (final double value : values) {
        if (fitsDouble(value, scale)) fits++;
      }
      if (fits > bestFits) {
        bestFits = fits;
        bestExponent = exponent;
      }
    }
    return bestExponent;
  }

  private static int chooseExponent(final float[] values) {
    int bestExponent = 0;
    int bestFits = -1;
    for (int exponent = 0; exponent <= MAXIMUM_DECIMAL_EXPONENT; exponent++) {
      final double scale = Math.pow(10.0, exponent);
      int fits = 0;
      for (final float value : values) {
        if (fitsFloat(value, scale)) fits++;
      }
      if (fits > bestFits) {
        bestFits = fits;
        bestExponent = exponent;
      }
    }
    return bestExponent;
  }

  private static boolean fitsDouble(final double value, final double scale) {
    if (!Double.isFinite(value)) return false;
    final double scaled = value * scale;
    if (!Double.isFinite(scaled) || Math.abs(scaled) >= 9.0e18) return false;
    final long rounded = Math.round(scaled);
    if (rounded == Long.MAX_VALUE || rounded == Long.MIN_VALUE) return false;
    return Double.doubleToRawLongBits((double) rounded / scale)
        == Double.doubleToRawLongBits(value);
  }

  private static boolean fitsFloat(final float value, final double scale) {
    if (!Float.isFinite(value)) return false;
    final double scaled = value * scale;
    if (!Double.isFinite(scaled) || Math.abs(scaled) >= 9.0e18) return false;
    final long rounded = Math.round(scaled);
    if (rounded == Long.MAX_VALUE || rounded == Long.MIN_VALUE) return false;
    return Float.floatToRawIntBits((float) (rounded / scale)) == Float.floatToRawIntBits(value);
  }
}

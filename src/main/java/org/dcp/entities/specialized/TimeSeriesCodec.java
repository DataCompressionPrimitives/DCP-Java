/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

import org.dcp.entities.bit.Bit;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Time-series primitives: delta-of-delta timestamp transforms and Gorilla-style XOR double coding.
 */
public final class TimeSeriesCodec {

  private TimeSeriesCodec() {}

  public static long[] deltaOfDelta(final long[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (values.length == 0) return new long[0];
    final long[] result = new long[values.length];
    result[0] = values[0];
    if (values.length == 1) return result;
    result[1] = values[1] - values[0];
    long previousDelta = result[1];
    for (int index = 2; index < values.length; index++) {
      final long delta = values[index] - values[index - 1];
      result[index] = delta - previousDelta;
      previousDelta = delta;
    }
    return result;
  }

  public static long[] inverseDeltaOfDelta(final long[] deltaOfDelta) {
    if (deltaOfDelta == null) {
      throw new IllegalArgumentException("Delta-of-delta values must not be null.");
    }
    if (deltaOfDelta.length == 0) return new long[0];
    final long[] values = new long[deltaOfDelta.length];
    values[0] = deltaOfDelta[0];
    if (deltaOfDelta.length == 1) return values;
    long delta = deltaOfDelta[1];
    values[1] = values[0] + delta;
    for (int index = 2; index < deltaOfDelta.length; index++) {
      delta += deltaOfDelta[index];
      values[index] = values[index - 1] + delta;
    }
    return values;
  }

  public static void writeDeltaOfDelta(final BitOutputStream output, final long[] values) {
    final long[] encoded = deltaOfDelta(values);
    new UnsignedInteger(encoded.length, 32).writeTo(output);
    for (final long value : encoded) {
      BitUtil.writeUnsignedLong(output, zigzagEncode(value), 64);
    }
  }

  public static long[] readDeltaOfDelta(final BitInputStream input) {
    final long count = new UnsignedInteger(32).readFrom(input).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Time-series count out of range: %d", count));
    }
    final long[] encoded = new long[(int) count];
    for (int index = 0; index < encoded.length; index++) {
      encoded[index] = zigzagDecode(BitUtil.readUnsignedLong(input, 64));
    }
    return inverseDeltaOfDelta(encoded);
  }

  public static void writeXorDoubles(final BitOutputStream output, final double[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    new UnsignedInteger(values.length, 32).writeTo(output);
    if (values.length == 0) return;
    long previous = Double.doubleToRawLongBits(values[0]);
    BitUtil.writeUnsignedLong(output, previous, 64);
    for (int index = 1; index < values.length; index++) {
      final long bits = Double.doubleToRawLongBits(values[index]);
      final long xor = bits ^ previous;
      if (xor == 0L) {
        output.writeBit(Bit.FALSE);
      } else {
        output.writeBit(Bit.TRUE);
        final int leading = Long.numberOfLeadingZeros(xor);
        final int trailing = Long.numberOfTrailingZeros(xor);
        final int meaningful = 64 - leading - trailing;
        new UnsignedInteger(leading, 6).writeTo(output);
        new UnsignedInteger(meaningful - 1, 6).writeTo(output);
        BitUtil.writeUnsignedLong(output, xor >>> trailing, meaningful);
      }
      previous = bits;
    }
  }

  public static double[] readXorDoubles(final BitInputStream input) {
    final long count = new UnsignedInteger(32).readFrom(input).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Time-series count out of range: %d", count));
    }
    final double[] values = new double[(int) count];
    if (values.length == 0) return values;
    long previous = BitUtil.readUnsignedLong(input, 64);
    values[0] = Double.longBitsToDouble(previous);
    for (int index = 1; index < values.length; index++) {
      final long bits;
      if (!input.readBit().value()) {
        bits = previous;
      } else {
        final int leading = (int) new UnsignedInteger(6).readFrom(input).value();
        final int meaningful = (int) new UnsignedInteger(6).readFrom(input).value() + 1;
        final int trailing = 64 - leading - meaningful;
        if (trailing < 0 || meaningful < 1 || meaningful > 64) {
          throw new IllegalArgumentException("Invalid XOR double window.");
        }
        final long payload = BitUtil.readUnsignedLong(input, meaningful);
        final long xor = payload << trailing;
        bits = previous ^ xor;
      }
      values[index] = Double.longBitsToDouble(bits);
      previous = bits;
    }
    return values;
  }

  private static long zigzagEncode(final long value) {
    return (value << 1) ^ (value >> 63);
  }

  private static long zigzagDecode(final long value) {
    return (value >>> 1) ^ -(value & 1L);
  }
}

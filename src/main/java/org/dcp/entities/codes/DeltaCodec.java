/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.primitives.Integer;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Delta encoding transform and bit-stream serializer for sequences of signed integers.
 *
 * <p>The first encoded value is the difference from zero, and each following encoded value is the
 * difference from the previous original value.
 */
public final class DeltaCodec {

  private DeltaCodec() {}

  public static long[] encode(final long[] values) {
    if (values == null) {
      throw new IllegalArgumentException("Values must not be null.");
    }
    final long[] deltas = new long[values.length];
    long previousValue = 0;
    for (int index = 0; index < values.length; index++) {
      try {
        deltas[index] = Math.subtractExact(values[index], previousValue);
      } catch (ArithmeticException arithmeticException) {
        throw new IllegalArgumentException("Delta value out of range.", arithmeticException);
      }
      previousValue = values[index];
    }
    return deltas;
  }

  public static long[] decode(final long[] deltas) {
    if (deltas == null) {
      throw new IllegalArgumentException("Deltas must not be null.");
    }
    final long[] values = new long[deltas.length];
    long currentValue = 0;
    for (int index = 0; index < deltas.length; index++) {
      try {
        currentValue = Math.addExact(currentValue, deltas[index]);
      } catch (ArithmeticException arithmeticException) {
        throw new IllegalArgumentException(
            "Delta decoded value out of range.", arithmeticException);
      }
      values[index] = currentValue;
    }
    return values;
  }

  public static void writeTo(
      final BitOutputStream bitOutputStream, final long[] values, final int deltaBits) {
    if (bitOutputStream == null) {
      throw new IllegalArgumentException("BitOutputStream must not be null.");
    }
    if (values == null) {
      throw new IllegalArgumentException("Values must not be null.");
    }
    if (deltaBits < 1 || deltaBits > 64) {
      throw new IllegalArgumentException(
          String.format("Delta width must be in range 1-64. Width: %d", deltaBits));
    }
    final long[] deltas = encode(values);
    new UnsignedInteger(values.length, 32).writeTo(bitOutputStream);
    for (final long delta : deltas) {
      new Integer(delta, deltaBits).writeTo(bitOutputStream);
    }
  }

  public static long[] readFrom(final BitInputStream bitInputStream, final int deltaBits) {
    if (bitInputStream == null) {
      throw new IllegalArgumentException("BitInputStream must not be null.");
    }
    if (deltaBits < 1 || deltaBits > 64) {
      throw new IllegalArgumentException(
          String.format("Delta width must be in range 1-64. Width: %d", deltaBits));
    }
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Delta count out of range. Count: %d", count));
    }
    final long[] deltas = new long[(int) count];
    for (int index = 0; index < deltas.length; index++) {
      deltas[index] = new Integer(deltaBits).readFrom(bitInputStream).value();
    }
    return decode(deltas);
  }
}

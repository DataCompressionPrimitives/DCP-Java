/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import java.io.ByteArrayOutputStream;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/** Maps values from their observed dynamic range to fixed-width unsigned integers and back. */
public final class DynamicRangeTransformer {

  private DynamicRangeTransformer() {}

  public static byte[] encode(final double[] values, final int bits) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (bits < 1 || bits > 32) {
      throw new IllegalArgumentException(String.format("Bits must be 1-32: %d", bits));
    }
    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    for (final double value : values) {
      if (Double.isNaN(value) || Double.isInfinite(value)) {
        throw new IllegalArgumentException("Values must be finite.");
      }
      minimum = Math.min(minimum, value);
      maximum = Math.max(maximum, value);
    }
    if (values.length == 0) {
      minimum = 0.0;
      maximum = 0.0;
    }
    final long levels = (1L << bits) - 1;
    final double range = maximum - minimum;
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream out = LossyCodecSupport.outputStream(output);
    LossyCodecSupport.writeInt32(out, values.length);
    LossyCodecSupport.writeInt32(out, bits);
    LossyCodecSupport.writeDouble(out, minimum);
    LossyCodecSupport.writeDouble(out, maximum);
    for (final double value : values) {
      final long quantized = range == 0.0 ? 0 : Math.round(((value - minimum) / range) * levels);
      BitUtil.writeUnsignedLong(out, quantized, bits);
    }
    return LossyCodecSupport.finish(output, out);
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = LossyCodecSupport.inputStream(encoded);
    final int count = LossyCodecSupport.readInt32(in);
    final int bits = LossyCodecSupport.readInt32(in);
    if (count < 0 || bits < 1 || bits > 32) {
      throw new IllegalArgumentException("Invalid dynamic range header.");
    }
    final double minimum = LossyCodecSupport.readDouble(in);
    final double maximum = LossyCodecSupport.readDouble(in);
    final double levels = (1L << bits) - 1;
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      final long quantized = BitUtil.readUnsignedLong(in, bits);
      result[index] =
          levels == 0 ? minimum : minimum + ((double) quantized / levels) * (maximum - minimum);
    }
    return result;
  }
}

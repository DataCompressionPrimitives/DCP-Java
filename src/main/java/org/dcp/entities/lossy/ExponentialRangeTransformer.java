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
package org.dcp.entities.lossy;

import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Logarithmic/exponential range quantizer for strictly positive values spanning many decades. */
public final class ExponentialRangeTransformer {

  private ExponentialRangeTransformer() {}

  public static byte[] encode(final double[] values, final int bits) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (bits < 1 || bits > 32) {
      throw new IllegalArgumentException(String.format("Bits must be 1-32: %d", bits));
    }
    double minimumLog = Double.POSITIVE_INFINITY;
    double maximumLog = Double.NEGATIVE_INFINITY;
    for (final double value : values) {
      if (!(value > 0.0) || Double.isInfinite(value)) {
        throw new IllegalArgumentException(
            String.format("Exponential range values must be positive finite: %s", value));
      }
      final double logarithm = Math.log(value);
      minimumLog = Math.min(minimumLog, logarithm);
      maximumLog = Math.max(maximumLog, logarithm);
    }
    if (values.length == 0) {
      minimumLog = 0.0;
      maximumLog = 0.0;
    }
    final long levels = (1L << bits) - 1;
    final double range = maximumLog - minimumLog;
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, values.length);
    LossyCodecSupport.writeInt(out, bits);
    LossyCodecSupport.writeDouble(out, minimumLog);
    LossyCodecSupport.writeDouble(out, maximumLog);
    for (final double value : values) {
      final long quantized =
          range == 0.0 ? 0 : Math.round(((Math.log(value) - minimumLog) / range) * levels);
      LossyCodecSupport.writeUnsigned(out, quantized, bits);
    }
    return out.toByteArray();
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int count = LossyCodecSupport.readInt(in);
    final int bits = LossyCodecSupport.readInt(in);
    if (count < 0 || bits < 1 || bits > 32) {
      throw new IllegalArgumentException("Invalid exponential range header.");
    }
    final double minimumLog = LossyCodecSupport.readDouble(in);
    final double maximumLog = LossyCodecSupport.readDouble(in);
    final double levels = (1L << bits) - 1;
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      final long quantized = LossyCodecSupport.readUnsigned(in, bits);
      final double logarithm =
          levels == 0
              ? minimumLog
              : minimumLog + ((double) quantized / levels) * (maximumLog - minimumLog);
      result[index] = Math.exp(logarithm);
    }
    return result;
  }
}

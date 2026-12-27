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

/** Uniform scalar quantizer with a fixed step size. */
public final class ScalarQuantizer {

  private ScalarQuantizer() {}

  public static byte[] encode(final double[] values, final double stepSize) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (!(stepSize > 0.0) || Double.isInfinite(stepSize)) {
      throw new IllegalArgumentException("Step size must be positive and finite.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream out = LossyCodecSupport.outputStream(output);
    LossyCodecSupport.writeInt32(out, values.length);
    LossyCodecSupport.writeDouble(out, stepSize);
    for (final double value : values) {
      final long quantized = Math.round(value / stepSize);
      if (quantized < Integer.MIN_VALUE || quantized > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(
            String.format("Quantized value out of range: %d", quantized));
      }
      LossyCodecSupport.writeInt32(out, (int) quantized);
    }
    return LossyCodecSupport.finish(output, out);
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = LossyCodecSupport.inputStream(encoded);
    final int count = LossyCodecSupport.readInt32(in);
    final double stepSize = LossyCodecSupport.readDouble(in);
    if (count < 0 || !(stepSize > 0.0)) {
      throw new IllegalArgumentException("Invalid scalar quantizer header.");
    }
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      result[index] = LossyCodecSupport.readInt32(in) * stepSize;
    }
    return result;
  }
}

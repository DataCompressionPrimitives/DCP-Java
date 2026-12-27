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

/** Self-similar decimation transformer: stores a coarse sample and interpolates the signal. */
public final class FractalTransformer {

  private FractalTransformer() {}

  public static byte[] encode(final double[] values, final int stride) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (stride < 1) {
      throw new IllegalArgumentException(String.format("Stride must be >= 1: %d", stride));
    }
    final int coarseLength = values.length == 0 ? 0 : ((values.length - 1) / stride) + 1;
    final double[] coarse = new double[coarseLength];
    for (int index = 0; index < coarseLength; index++) {
      coarse[index] = values[index * stride];
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream out = LossyCodecSupport.outputStream(output);
    LossyCodecSupport.writeInt32(out, values.length);
    LossyCodecSupport.writeInt32(out, stride);
    LossyCodecSupport.writeDoubles(out, coarse);
    return LossyCodecSupport.finish(output, out);
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = LossyCodecSupport.inputStream(encoded);
    final int length = LossyCodecSupport.readInt32(in);
    final int stride = LossyCodecSupport.readInt32(in);
    final double[] coarse = LossyCodecSupport.readDoubles(in);
    if (length < 0 || stride < 1) {
      throw new IllegalArgumentException("Invalid fractal transform header.");
    }
    final double[] result = new double[length];
    for (int index = 0; index < length; index++) {
      final int coarseIndex = index / stride;
      if (coarseIndex + 1 >= coarse.length) {
        result[index] = coarse[coarseIndex];
      } else {
        final double fraction = (double) (index % stride) / stride;
        result[index] =
            coarse[coarseIndex] + fraction * (coarse[coarseIndex + 1] - coarse[coarseIndex]);
      }
    }
    return result;
  }
}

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

/** Quantizes values into fixed-width bands and reconstructs band midpoints. */
public final class BandingTransformer {

  private BandingTransformer() {}

  public static byte[] encode(final double[] values, final double bandWidth) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (!(bandWidth > 0.0) || Double.isInfinite(bandWidth)) {
      throw new IllegalArgumentException("Band width must be positive and finite.");
    }
    double origin = 0.0;
    if (values.length > 0) {
      origin = values[0];
      for (final double value : values) {
        origin = Math.min(origin, value);
      }
    }
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, values.length);
    LossyCodecSupport.writeDouble(out, origin);
    LossyCodecSupport.writeDouble(out, bandWidth);
    for (final double value : values) {
      final long band = Math.round((value - origin) / bandWidth);
      LossyCodecSupport.writeInt(out, (int) band);
    }
    return out.toByteArray();
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int count = LossyCodecSupport.readInt(in);
    final double origin = LossyCodecSupport.readDouble(in);
    final double bandWidth = LossyCodecSupport.readDouble(in);
    if (count < 0 || !(bandWidth > 0.0)) {
      throw new IllegalArgumentException("Invalid banding header.");
    }
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      final int band = LossyCodecSupport.readInt(in);
      result[index] = origin + (band + 0.5) * bandWidth;
    }
    return result;
  }
}

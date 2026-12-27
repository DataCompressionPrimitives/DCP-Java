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

/** Periodic wave transformer: averages each residue class modulo a period and repeats it. */
public final class PeriodicWaveTransformer {

  private PeriodicWaveTransformer() {}

  public static byte[] encode(final double[] values, final int period) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (period < 1 || period > 65536) {
      throw new IllegalArgumentException(String.format("Period must be 1-65536: %d", period));
    }
    final double[] sums = new double[period];
    final int[] counts = new int[period];
    for (int index = 0; index < values.length; index++) {
      final int residue = index % period;
      sums[residue] += values[index];
      counts[residue]++;
    }
    final double[] pattern = new double[period];
    for (int residue = 0; residue < period; residue++) {
      pattern[residue] = counts[residue] == 0 ? 0.0 : sums[residue] / counts[residue];
    }
    final ByteArrayBitOutputStream out = new ByteArrayBitOutputStream();
    LossyCodecSupport.writeInt(out, values.length);
    LossyCodecSupport.writeInt(out, period);
    LossyCodecSupport.writeDoubles(out, pattern);
    return out.toByteArray();
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = new ByteArrayBitInputStream(encoded);
    final int length = LossyCodecSupport.readInt(in);
    final int period = LossyCodecSupport.readInt(in);
    final double[] pattern = LossyCodecSupport.readDoubles(in);
    if (length < 0 || period < 1 || pattern.length != period) {
      throw new IllegalArgumentException("Invalid periodic wave header.");
    }
    final double[] result = new double[length];
    for (int index = 0; index < length; index++) {
      result[index] = pattern[index % period];
    }
    return result;
  }
}

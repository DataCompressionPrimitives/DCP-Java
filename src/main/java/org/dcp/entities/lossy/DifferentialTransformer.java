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

/** Differential transformer: stores successive differences and reconstructs by integration. */
public final class DifferentialTransformer {

  private DifferentialTransformer() {}

  public static double[] transform(final double[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    final double[] deltas = new double[values.length];
    double previous = 0.0;
    for (int index = 0; index < values.length; index++) {
      deltas[index] = values[index] - previous;
      previous = values[index];
    }
    return deltas;
  }

  public static double[] inverse(final double[] deltas) {
    if (deltas == null) throw new IllegalArgumentException("Deltas must not be null.");
    final double[] values = new double[deltas.length];
    double running = 0.0;
    for (int index = 0; index < deltas.length; index++) {
      running += deltas[index];
      values[index] = running;
    }
    return values;
  }

  public static byte[] encode(final double[] values) {
    final double[] deltas = transform(values);
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream out = LossyCodecSupport.outputStream(output);
    LossyCodecSupport.writeDoubles(out, deltas);
    return LossyCodecSupport.finish(output, out);
  }

  public static double[] decode(final byte[] encoded) {
    final BitInputStream in = LossyCodecSupport.inputStream(encoded);
    return inverse(LossyCodecSupport.readDoubles(in));
  }
}

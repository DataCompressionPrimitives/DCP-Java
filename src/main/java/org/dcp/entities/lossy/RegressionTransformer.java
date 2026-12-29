/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Linear regression transformer fitting y = intercept + slope * x and reconstructing the line. */
public final class RegressionTransformer {

  private RegressionTransformer() {}

  public static double[] fitLinear(final double[] values) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    final int count = values.length;
    final double meanX = (count - 1) / 2.0;
    double meanY = 0.0;
    for (final double value : values) meanY += value;
    meanY = count == 0 ? 0.0 : meanY / count;
    double covariance = 0.0;
    double varianceX = 0.0;
    for (int index = 0; index < count; index++) {
      final double dx = index - meanX;
      covariance += dx * (values[index] - meanY);
      varianceX += dx * dx;
    }
    final double slope = varianceX == 0.0 ? 0.0 : covariance / varianceX;
    final double intercept = meanY - slope * meanX;
    return new double[] {intercept, slope};
  }

  public static void writeTo(final BitOutputStream out, final double[] values) {
    final double[] coefficients = fitLinear(values);
    BitStreamCodecSupport.writeInt(out, values.length);
    BitStreamCodecSupport.writeDouble(out, coefficients[0]);
    BitStreamCodecSupport.writeDouble(out, coefficients[1]);
  }

  public static double[] readFrom(final BitInputStream in) {
    final int count = BitStreamCodecSupport.readInt(in);
    final double intercept = BitStreamCodecSupport.readDouble(in);
    final double slope = BitStreamCodecSupport.readDouble(in);
    if (count < 0) throw new IllegalArgumentException("Invalid regression count.");
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      result[index] = intercept + slope * index;
    }
    return result;
  }
}

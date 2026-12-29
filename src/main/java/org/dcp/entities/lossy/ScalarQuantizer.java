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

/** Uniform scalar quantizer with a fixed step size. */
public final class ScalarQuantizer {

  private ScalarQuantizer() {}

  public static int quantize(final double value, final double stepSize) {
    validateStep(stepSize);
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      throw new IllegalArgumentException(String.format("Value must be finite: %s", value));
    }
    final long quantized = Math.round(value / stepSize);
    if (quantized < Integer.MIN_VALUE || quantized > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Quantized value out of range: %d", quantized));
    }
    return (int) quantized;
  }

  public static double dequantize(final int quantized, final double stepSize) {
    validateStep(stepSize);
    return quantized * stepSize;
  }

  public static int[] quantize(final double[] values, final double stepSize) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    validateStep(stepSize);
    final int[] result = new int[values.length];
    for (int index = 0; index < values.length; index++) {
      result[index] = quantize(values[index], stepSize);
    }
    return result;
  }

  public static double[] dequantize(final int[] quantized, final double stepSize) {
    if (quantized == null) throw new IllegalArgumentException("Quantized values must not be null.");
    validateStep(stepSize);
    final double[] result = new double[quantized.length];
    for (int index = 0; index < quantized.length; index++) {
      result[index] = dequantize(quantized[index], stepSize);
    }
    return result;
  }

  public static double[] dequantize(final byte[] quantized, final double stepSize) {
    if (quantized == null) throw new IllegalArgumentException("Quantized values must not be null.");
    validateStep(stepSize);
    final double[] result = new double[quantized.length];
    for (int index = 0; index < quantized.length; index++) {
      result[index] = quantized[index] * stepSize;
    }
    return result;
  }

  private static void validateStep(final double stepSize) {
    if (!(stepSize > 0.0) || Double.isInfinite(stepSize)) {
      throw new IllegalArgumentException("Step size must be positive and finite.");
    }
  }

  public static void writeTo(
      final BitOutputStream out, final double[] values, final double stepSize) {
    final int[] quantized = quantize(values, stepSize);
    BitStreamCodecSupport.writeInt(out, quantized.length);
    BitStreamCodecSupport.writeDouble(out, stepSize);
    for (final int value : quantized) {
      BitStreamCodecSupport.writeInt(out, value);
    }
  }

  public static double[] readFrom(final BitInputStream in) {
    final int count = BitStreamCodecSupport.readInt(in);
    final double stepSize = BitStreamCodecSupport.readDouble(in);
    if (count < 0 || !(stepSize > 0.0)) {
      throw new IllegalArgumentException("Invalid scalar quantizer header.");
    }
    final double[] result = new double[count];
    for (int index = 0; index < count; index++) {
      result[index] = BitStreamCodecSupport.readInt(in) * stepSize;
    }
    return result;
  }
}

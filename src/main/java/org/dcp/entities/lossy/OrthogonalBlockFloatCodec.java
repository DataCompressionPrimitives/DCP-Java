/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import org.dcp.entities.signal.DiscreteCosineTransform;

/**
 * Error-bounded orthogonal block float compression using an orthonormal DCT and scalar
 * quantization.
 *
 * <p>Each coefficient is quantized with step {@code 2 * maxAbsoluteError / sqrt(blockSize)}. Since
 * the DCT is orthonormal, the maximum coefficient error {@code step / 2} yields an L2 spatial error
 * of at most {@code sqrt(blockSize) * step / 2 = maxAbsoluteError}, which bounds the per-sample
 * absolute error. The hint is immutable; results hold defensive copies.
 */
public final class OrthogonalBlockFloatCodec {

  /** Immutable block configuration. */
  public static final class Hint {
    private final int blockSize;
    private final double maxAbsoluteError;

    public Hint(final int blockSize, final double maxAbsoluteError) {
      if (blockSize <= 0) {
        throw new IllegalArgumentException(
            String.format("Block size must be positive: %d", blockSize));
      }
      if (!(maxAbsoluteError > 0.0) || Double.isInfinite(maxAbsoluteError)) {
        throw new IllegalArgumentException("Max absolute error must be positive and finite.");
      }
      this.blockSize = blockSize;
      this.maxAbsoluteError = maxAbsoluteError;
    }

    public int blockSize() {
      return blockSize;
    }

    public double maxAbsoluteError() {
      return maxAbsoluteError;
    }

    public double stepSize() {
      return 2.0 * maxAbsoluteError / Math.sqrt(blockSize);
    }
  }

  /** Immutable quantized DCT coefficient result. */
  public static final class Result {
    private final int valueCount;
    private final int blockSize;
    private final double maxAbsoluteError;
    private final double stepSize;
    private final int[] coefficients;

    private Result(
        final int valueCount,
        final int blockSize,
        final double maxAbsoluteError,
        final double stepSize,
        final int[] coefficients) {
      this.valueCount = valueCount;
      this.blockSize = blockSize;
      this.maxAbsoluteError = maxAbsoluteError;
      this.stepSize = stepSize;
      this.coefficients = coefficients.clone();
    }

    public int valueCount() {
      return valueCount;
    }

    public int blockSize() {
      return blockSize;
    }

    public double maxAbsoluteError() {
      return maxAbsoluteError;
    }

    public double stepSize() {
      return stepSize;
    }

    public int[] coefficients() {
      return coefficients.clone();
    }

    public int blockCount() {
      return coefficients.length / blockSize;
    }
  }

  private OrthogonalBlockFloatCodec() {}

  public static Result compress(final float[] values, final Hint hint) {
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    if (hint == null) throw new IllegalArgumentException("Hint must not be null.");
    final int blockSize = hint.blockSize();
    final int blockCount = values.length == 0 ? 0 : (values.length + blockSize - 1) / blockSize;
    final double[] inputBlock = new double[blockSize];
    final int[] coefficients = new int[blockCount * blockSize];
    final double step = hint.stepSize();
    for (int block = 0; block < blockCount; block++) {
      for (int index = 0; index < blockSize; index++) {
        final int source = block * blockSize + index;
        inputBlock[index] = source < values.length ? values[source] : 0.0;
      }
      final double[] transformed = DiscreteCosineTransform.forward(inputBlock);
      for (int index = 0; index < blockSize; index++) {
        coefficients[block * blockSize + index] =
            ScalarQuantizer.quantize(transformed[index], step);
      }
    }
    return new Result(values.length, blockSize, hint.maxAbsoluteError(), step, coefficients);
  }

  public static float[] decompress(final Result result) {
    if (result == null) throw new IllegalArgumentException("Result must not be null.");
    final float[] restored = new float[result.valueCount()];
    final int blockSize = result.blockSize();
    final double[] coefficients = new double[blockSize];
    final int blockCount = result.blockCount();
    for (int block = 0; block < blockCount; block++) {
      for (int index = 0; index < blockSize; index++) {
        coefficients[index] =
            ScalarQuantizer.dequantize(
                result.coefficients[block * blockSize + index], result.stepSize());
      }
      final double[] spatial = DiscreteCosineTransform.inverse(coefficients);
      for (int index = 0; index < blockSize; index++) {
        final int destination = block * blockSize + index;
        if (destination < restored.length) {
          restored[destination] = (float) spatial[index];
        }
      }
    }
    return restored;
  }
}

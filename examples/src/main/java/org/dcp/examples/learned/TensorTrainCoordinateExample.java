/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.learned;

import java.util.Arrays;
import java.util.List;
import org.dcp.entities.lossy.GroupWiseQuantizer;
import org.dcp.entities.lossy.TensorTrainPacking;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Coordinate function stored as quantized tensor-train cores and evaluated by contraction.
 *
 * <p>A small two-dimensional analytic function is represented by two TT cores (rank 3), quantized
 * with group-wise INT4, packed/unpacked through {@link TensorTrainPacking}, and queried at several
 * coordinates by contracting the cores without materializing every intermediate lookup.
 */
public final class TensorTrainCoordinateExample {

  private static final int GRID_SIZE = 16;
  private static final int RANK = 3;
  private static final int GROUP_SIZE = 16;
  private static final int[] QUERY_X = {0, 3, 8, 12, 15, 5};
  private static final int[] QUERY_Y = {0, 7, 8, 4, 15, 11};

  public static final class Result {
    public final int gridSize;
    public final int parameterCount;
    public final int packedBytes;
    public final int queryCount;
    public final double maxAbsError;
    public final double coreVersusDenseError;
    public final boolean packRoundTrip;

    Result(
        final int gridSize,
        final int parameterCount,
        final int packedBytes,
        final int queryCount,
        final double maxAbsError,
        final double coreVersusDenseError,
        final boolean packRoundTrip) {
      this.gridSize = gridSize;
      this.parameterCount = parameterCount;
      this.packedBytes = packedBytes;
      this.queryCount = queryCount;
      this.maxAbsError = maxAbsError;
      this.coreVersusDenseError = coreVersusDenseError;
      this.packRoundTrip = packRoundTrip;
    }
  }

  private TensorTrainCoordinateExample() {}

  public static Result run() {
    final TensorTrainPacking.Core first =
        new TensorTrainPacking.Core(1, GRID_SIZE, RANK, firstCoreValues());
    final TensorTrainPacking.Core second =
        new TensorTrainPacking.Core(RANK, GRID_SIZE, 1, secondCoreValues());
    final List<TensorTrainPacking.Core> quantized =
        Arrays.asList(quantizeCore(first), quantizeCore(second));
    final byte[] packed;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      TensorTrainPacking.pack(output, quantized);
      packed = output.toByteArray();
    }
    final List<TensorTrainPacking.Core> unpacked =
        TensorTrainPacking.unpack(new ByteArrayBitInputStream(packed));
    boolean packRoundTrip = unpacked.size() == quantized.size();
    for (int index = 0; packRoundTrip && index < quantized.size(); index++) {
      packRoundTrip = Arrays.equals(quantized.get(index).values(), unpacked.get(index).values());
    }
    final double[] dense = TensorTrainPacking.contract(unpacked);
    double maxAbsError = 0.0;
    double coreVersusDenseError = 0.0;
    for (int query = 0; query < QUERY_X.length; query++) {
      final double x = coordinate(QUERY_X[query]);
      final double y = coordinate(QUERY_Y[query]);
      final double expected = coordinateFunction(x, y);
      final double viaCore =
          TensorTrainPacking.contractAt(unpacked, QUERY_X[query], QUERY_Y[query]);
      final double viaDense = dense[QUERY_X[query] * GRID_SIZE + QUERY_Y[query]];
      maxAbsError = Math.max(maxAbsError, Math.abs(expected - viaCore));
      coreVersusDenseError = Math.max(coreVersusDenseError, Math.abs(viaCore - viaDense));
    }
    final int parameterCount =
        first.leftRank() * first.physicalSize() * first.rightRank()
            + second.leftRank() * second.physicalSize() * second.rightRank();
    return new Result(
        GRID_SIZE,
        parameterCount,
        packed.length,
        QUERY_X.length,
        maxAbsError,
        coreVersusDenseError,
        packRoundTrip);
  }

  private static double[] firstCoreValues() {
    final double[] values = new double[GRID_SIZE * RANK];
    for (int xIndex = 0; xIndex < GRID_SIZE; xIndex++) {
      final double x = coordinate(xIndex);
      values[xIndex * RANK] = 0.5;
      values[xIndex * RANK + 1] = x;
      values[xIndex * RANK + 2] = 0.25 * Math.sin(Math.PI * x);
    }
    return values;
  }

  private static double[] secondCoreValues() {
    final double[] values = new double[RANK * GRID_SIZE];
    for (int yIndex = 0; yIndex < GRID_SIZE; yIndex++) {
      final double y = coordinate(yIndex);
      values[yIndex] = 1.0;
      values[GRID_SIZE + yIndex] = 0.75 * y;
      values[2 * GRID_SIZE + yIndex] = Math.cos(Math.PI * y);
    }
    return values;
  }

  private static TensorTrainPacking.Core quantizeCore(final TensorTrainPacking.Core core) {
    final double[] source = core.values();
    final float[] floatValues = new float[source.length];
    for (int index = 0; index < source.length; index++) floatValues[index] = (float) source[index];
    final GroupWiseQuantizer.Quantized quantized =
        GroupWiseQuantizer.quantize(floatValues, GROUP_SIZE, GroupWiseQuantizer.Format.INT4, 0);
    final float[] restored = GroupWiseQuantizer.dequantize(quantized);
    final double[] values = new double[restored.length];
    for (int index = 0; index < restored.length; index++) values[index] = restored[index];
    return new TensorTrainPacking.Core(
        core.leftRank(), core.physicalSize(), core.rightRank(), values);
  }

  private static double coordinate(final int index) {
    return -1.0 + 2.0 * index / (GRID_SIZE - 1);
  }

  private static double coordinateFunction(final double x, final double y) {
    return 0.5 + 0.75 * x * y + 0.25 * Math.sin(Math.PI * x) * Math.cos(Math.PI * y);
  }

  public static void main(final String[] args) {
    final Result result = run();
    System.out.printf(
        "Tensor-train coordinate: grid=%dx%d params=%d packed=%d bytes queries=%d "
            + "maxErr=%.4f denseErr=%.6f exactPack=%s%n",
        result.gridSize,
        result.gridSize,
        result.parameterCount,
        result.packedBytes,
        result.queryCount,
        result.maxAbsError,
        result.coreVersusDenseError,
        result.packRoundTrip);
  }
}

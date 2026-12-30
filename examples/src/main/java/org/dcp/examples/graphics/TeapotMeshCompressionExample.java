/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import java.io.IOException;
import org.dcp.entities.codes.FrameOfReference;
import org.dcp.entities.graphics.Morton3D;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Real-world Utah teapot OBJ compression showcase.
 *
 * <p>Loads the public-domain Utah teapot mesh, Morton-sorts its vertices, quantizes coordinates to
 * six decimal places, compresses them as frame-of-reference integer columns, and verifies exact
 * reconstruction of the quantized vertex grid.
 */
public final class TeapotMeshCompressionExample {

  private static final double SCALE = 1_000_000.0;

  public static final class Statistics {
    public final int vertexCount;
    public final int faceCount;
    public final int rawBytes;
    public final int compressedBytes;
    public final boolean roundTrip;

    Statistics(
        final int vertexCount,
        final int faceCount,
        final int rawBytes,
        final int compressedBytes,
        final boolean roundTrip) {
      this.vertexCount = vertexCount;
      this.faceCount = faceCount;
      this.rawBytes = rawBytes;
      this.compressedBytes = compressedBytes;
      this.roundTrip = roundTrip;
    }
  }

  private TeapotMeshCompressionExample() {}

  public static Statistics run() throws IOException {
    final TeapotObj.Mesh mesh = TeapotObj.load();
    final double[][] vertices = mesh.vertices;
    final int faceCount = mesh.faceCount;
    final int count = vertices.length;
    final double[] min = {
      Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY
    };
    final double[] max = {
      Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY
    };
    for (final double[] vertex : vertices) {
      for (int axis = 0; axis < 3; axis++) {
        min[axis] = Math.min(min[axis], vertex[axis]);
        max[axis] = Math.max(max[axis], vertex[axis]);
      }
    }
    final int[] mx = new int[count];
    final int[] my = new int[count];
    final int[] mz = new int[count];
    for (int index = 0; index < count; index++) {
      final double[] vertex = vertices[index];
      mx[index] = quantize(vertex[0], min[0], max[0]);
      my[index] = quantize(vertex[1], min[1], max[1]);
      mz[index] = quantize(vertex[2], min[2], max[2]);
    }
    final int[] order = Morton3D.sortOrder(mx, my, mz);
    final int[] xs = new int[count];
    final int[] ys = new int[count];
    final int[] zs = new int[count];
    for (int index = 0; index < count; index++) {
      final double[] vertex = vertices[order[index]];
      xs[index] = (int) Math.round(vertex[0] * SCALE);
      ys[index] = (int) Math.round(vertex[1] * SCALE);
      zs[index] = (int) Math.round(vertex[2] * SCALE);
    }
    final byte[] encoded;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      FrameOfReference.writeInts(output, xs, 256);
      FrameOfReference.writeInts(output, ys, 256);
      FrameOfReference.writeInts(output, zs, 256);
      encoded = output.toByteArray();
    }
    // Decode all three columns from fresh streams to verify exact values.
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final int[] restoredX = FrameOfReference.readInts(input);
    final int[] restoredY = FrameOfReference.readInts(input);
    final int[] restoredZ = FrameOfReference.readInts(input);
    final boolean roundTrip =
        java.util.Arrays.equals(xs, restoredX)
            && java.util.Arrays.equals(ys, restoredY)
            && java.util.Arrays.equals(zs, restoredZ);
    final int rawBytes = count * 3 * Integer.BYTES;
    return new Statistics(count, faceCount, rawBytes, encoded.length, roundTrip);
  }

  public static void main(final String[] args) throws IOException {
    final Statistics statistics = run();
    System.out.printf(
        "Utah teapot: vertices=%d faces=%d raw=%d bytes FOR=%d bytes saved=%.1f%% exact=%s%n",
        statistics.vertexCount,
        statistics.faceCount,
        statistics.rawBytes,
        statistics.compressedBytes,
        100.0 * (statistics.rawBytes - statistics.compressedBytes) / statistics.rawBytes,
        statistics.roundTrip);
  }

  private static int quantize(final double value, final double minimum, final double maximum) {
    final double span = maximum - minimum;
    if (span == 0.0) return 0;
    final int maximumCoordinate = (1 << Morton3D.BITS_PER_COORDINATE) - 1;
    return (int)
        Math.max(
            0,
            Math.min(maximumCoordinate, Math.round((value - minimum) / span * maximumCoordinate)));
  }
}

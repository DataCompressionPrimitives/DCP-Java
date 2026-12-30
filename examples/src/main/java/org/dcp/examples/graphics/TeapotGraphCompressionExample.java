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
import java.util.Arrays;
import java.util.TreeSet;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.graphics.Morton3D;
import org.dcp.entities.primitives.Base128Varint;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.examples.ExampleStreams;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Composable graph compression showcase on the real Utah teapot mesh.
 *
 * <p>Faces are expanded into an undirected vertex-adjacency graph, vertices are reordered by {@link
 * Morton3D}, and the CSR adjacency is delta-coded with {@link Base128Varint} then compressed with
 * {@link RangeCodec}. This demonstrates composing DCP primitives into a graph codec pipeline:
 * Morton ordering + CSR + varint deltas + entropy coding.
 */
public final class TeapotGraphCompressionExample {

  private static final byte[] MAGIC = {'D', 'C', 'P', 'G', 'R', 'A', 'P', 'H'};
  private static final int VERSION = 1;
  private static final int MORTON_BITS = 10;
  private static final int MORTON_MAXIMUM = (1 << MORTON_BITS) - 1;

  public static final class Result {
    public final int vertexCount;
    public final int triangleCount;
    public final int undirectedEdgeCount;
    public final int directedAdjacencyCount;
    public final int rawBytes;
    public final int compressedBytes;
    public final boolean roundTrip;

    Result(
        final int vertexCount,
        final int triangleCount,
        final int undirectedEdgeCount,
        final int directedAdjacencyCount,
        final int rawBytes,
        final int compressedBytes,
        final boolean roundTrip) {
      this.vertexCount = vertexCount;
      this.triangleCount = triangleCount;
      this.undirectedEdgeCount = undirectedEdgeCount;
      this.directedAdjacencyCount = directedAdjacencyCount;
      this.rawBytes = rawBytes;
      this.compressedBytes = compressedBytes;
      this.roundTrip = roundTrip;
    }
  }

  private TeapotGraphCompressionExample() {}

  public static Result run() throws IOException {
    final TeapotObj.Mesh mesh = TeapotObj.load();
    final int vertexCount = mesh.vertices.length;
    @SuppressWarnings("unchecked")
    final TreeSet<Integer>[] unordered = new TreeSet[vertexCount];
    for (int vertex = 0; vertex < vertexCount; vertex++) {
      unordered[vertex] = new TreeSet<>();
    }
    for (final int[] face : mesh.faces) {
      for (int edge = 0; edge < 3; edge++) {
        final int first = face[edge];
        final int second = face[(edge + 1) % 3];
        if (first == second) continue;
        unordered[first].add(second);
        unordered[second].add(first);
      }
    }
    final int[] order = mortonOrder(mesh.vertices);
    final int[] newIndex = new int[vertexCount];
    for (int index = 0; index < vertexCount; index++) {
      newIndex[order[index]] = index;
    }
    final int[][] adjacency = new int[vertexCount][];
    int directedCount = 0;
    for (int index = 0; index < vertexCount; index++) {
      final TreeSet<Integer> remapped = new TreeSet<>();
      for (final int neighbor : unordered[order[index]]) {
        remapped.add(newIndex[neighbor]);
      }
      adjacency[index] = new int[remapped.size()];
      int position = 0;
      for (final int neighbor : remapped) {
        adjacency[index][position++] = neighbor;
      }
      directedCount += adjacency[index].length;
    }
    final byte[] encoded = encode(adjacency, directedCount);
    final int[][] decoded = decode(encoded);
    boolean roundTrip = decoded.length == adjacency.length;
    for (int index = 0; roundTrip && index < adjacency.length; index++) {
      roundTrip = Arrays.equals(adjacency[index], decoded[index]);
    }
    final int rawBytes = vertexCount * Integer.BYTES + directedCount * Integer.BYTES;
    return new Result(
        vertexCount,
        mesh.faces.length,
        directedCount / 2,
        directedCount,
        rawBytes,
        encoded.length,
        roundTrip);
  }

  public static byte[] encode(final int[][] adjacency, final int directedCount) {
    if (adjacency == null) throw new IllegalArgumentException("Adjacency must not be null.");
    final ByteArrayBitOutputStream varints = new ByteArrayBitOutputStream();
    try {
      for (final int[] row : adjacency) {
        if (row == null) throw new IllegalArgumentException("Adjacency row must not be null.");
        Base128Varint.writeUnsigned(varints, row.length);
      }
      for (final int[] row : adjacency) {
        int previous = -1;
        for (final int neighbor : row) {
          if (neighbor <= previous || neighbor >= adjacency.length) {
            throw new IllegalArgumentException("Adjacency rows must be sorted and in range.");
          }
          Base128Varint.writeUnsigned(varints, neighbor - previous);
          previous = neighbor;
        }
      }
    } finally {
      varints.close();
    }
    final byte[] varintData = varints.toByteArray();
    final byte[] compressed = ExampleStreams.encode(new RangeCodec(), varintData);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      output.writeBytes(MAGIC);
      new UnsignedInteger(VERSION, 8).writeTo(output);
      new UnsignedInteger(adjacency.length, 32).writeTo(output);
      new UnsignedInteger(directedCount, 32).writeTo(output);
      new UnsignedInteger(varintData.length, 32).writeTo(output);
      new UnsignedInteger(compressed.length, 32).writeTo(output);
      output.writeBytes(compressed);
      return output.toByteArray();
    }
  }

  public static int[][] decode(final byte[] encoded) {
    if (encoded == null) throw new IllegalArgumentException("Encoded graph must not be null.");
    if (encoded.length < MAGIC.length + 1 + 4 * Integer.BYTES) {
      throw new IllegalArgumentException("Truncated graph stream header.");
    }
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final byte[] magic = new byte[MAGIC.length];
    input.readBytes(magic, 0, magic.length);
    if (!Arrays.equals(MAGIC, magic)) {
      throw new IllegalArgumentException("Invalid graph stream magic.");
    }
    final int version = (int) new UnsignedInteger(8).readFrom(input).value();
    if (version != VERSION) {
      throw new IllegalArgumentException("Unsupported graph stream version: " + version);
    }
    final int vertexCount = (int) new UnsignedInteger(32).readFrom(input).value();
    final int directedCount = (int) new UnsignedInteger(32).readFrom(input).value();
    final int varintLength = (int) new UnsignedInteger(32).readFrom(input).value();
    final int compressedLength = (int) new UnsignedInteger(32).readFrom(input).value();
    if (vertexCount < 0 || directedCount < 0 || varintLength < 0 || compressedLength < 0) {
      throw new IllegalArgumentException("Invalid graph stream header.");
    }
    final byte[] compressed = new byte[compressedLength];
    input.readBytes(compressed, 0, compressedLength);
    final byte[] varintData = ExampleStreams.decode(new RangeCodec(), compressed, varintLength);
    final ByteArrayBitInputStream varintInput = new ByteArrayBitInputStream(varintData);
    final int[] degrees = new int[vertexCount];
    int total = 0;
    for (int vertex = 0; vertex < vertexCount; vertex++) {
      final long degree = Base128Varint.readUnsigned(varintInput);
      if (degree < 0 || degree > vertexCount || total + degree > directedCount) {
        throw new IllegalArgumentException("Invalid graph degree.");
      }
      degrees[vertex] = (int) degree;
      total += degrees[vertex];
    }
    if (total != directedCount) {
      throw new IllegalArgumentException("Graph degree sum does not match edge count.");
    }
    final int[][] adjacency = new int[vertexCount][];
    for (int vertex = 0; vertex < vertexCount; vertex++) {
      adjacency[vertex] = new int[degrees[vertex]];
      int previous = -1;
      for (int index = 0; index < degrees[vertex]; index++) {
        final long delta = Base128Varint.readUnsigned(varintInput);
        if (delta < 1 || delta > vertexCount || previous + delta >= vertexCount) {
          throw new IllegalArgumentException("Invalid graph adjacency delta.");
        }
        previous += (int) delta;
        adjacency[vertex][index] = previous;
      }
    }
    return adjacency;
  }

  private static int[] mortonOrder(final double[][] vertices) {
    final double[] minimum = {
      Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY
    };
    final double[] maximum = {
      Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY
    };
    for (final double[] vertex : vertices) {
      for (int axis = 0; axis < 3; axis++) {
        minimum[axis] = Math.min(minimum[axis], vertex[axis]);
        maximum[axis] = Math.max(maximum[axis], vertex[axis]);
      }
    }
    final int[] x = new int[vertices.length];
    final int[] y = new int[vertices.length];
    final int[] z = new int[vertices.length];
    for (int index = 0; index < vertices.length; index++) {
      x[index] = quantize(vertices[index][0], minimum[0], maximum[0]);
      y[index] = quantize(vertices[index][1], minimum[1], maximum[1]);
      z[index] = quantize(vertices[index][2], minimum[2], maximum[2]);
    }
    return Morton3D.sortOrder(x, y, z);
  }

  private static int quantize(final double value, final double minimum, final double maximum) {
    if (maximum <= minimum) return 0;
    return (int) Math.round((value - minimum) / (maximum - minimum) * MORTON_MAXIMUM);
  }

  public static void main(final String[] args) throws IOException {
    final Result result = run();
    final double ratio =
        result.rawBytes == 0 ? 0.0 : 100.0 * result.compressedBytes / result.rawBytes;
    System.out.printf(
        "Teapot graph: vertices=%d triangles=%d edges=%d directed=%d raw=%d bytes compressed=%d bytes ratio=%.1f%% exact=%s%n",
        result.vertexCount,
        result.triangleCount,
        result.undirectedEdgeCount,
        result.directedAdjacencyCount,
        result.rawBytes,
        result.compressedBytes,
        ratio,
        result.roundTrip);
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Shared loader for the public Utah teapot OBJ vertex fixture. */
final class TeapotObj {

  static final class Mesh {
    final double[][] vertices;
    final int[][] faces;
    final int faceCount;

    Mesh(final double[][] vertices, final int[][] faces, final int faceCount) {
      this.vertices = vertices;
      this.faces = faces;
      this.faceCount = faceCount;
    }
  }

  private TeapotObj() {}

  static Mesh load() throws IOException {
    final List<double[]> vertices = new ArrayList<>();
    final List<int[]> faces = new ArrayList<>();
    int faceCount = 0;
    final InputStream stream = TeapotObj.class.getResourceAsStream("/public/model/teapot.obj");
    if (stream == null) {
      throw new IOException("Missing teapot.obj resource.");
    }
    try (BufferedReader reader =
        new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.startsWith("v ")) {
          final String[] parts = line.trim().split("\\s+");
          vertices.add(
              new double[] {
                Double.parseDouble(parts[1]),
                Double.parseDouble(parts[2]),
                Double.parseDouble(parts[3])
              });
        } else if (line.startsWith("f ")) {
          faceCount++;
          final String[] tokens = line.trim().split("\\s+");
          final int[] polygon = new int[tokens.length - 1];
          for (int index = 1; index < tokens.length; index++) {
            final String vertexToken = tokens[index].split("/")[0];
            int vertex = Integer.parseInt(vertexToken);
            vertex = vertex < 0 ? vertices.size() + vertex : vertex - 1;
            if (vertex < 0 || vertex >= vertices.size()) {
              throw new IOException("Invalid teapot face vertex: " + vertexToken);
            }
            polygon[index - 1] = vertex;
          }
          for (int index = 1; index + 1 < polygon.length; index++) {
            faces.add(new int[] {polygon[0], polygon[index], polygon[index + 1]});
          }
        }
      }
    }
    return new Mesh(
        vertices.toArray(new double[vertices.size()][]),
        faces.toArray(new int[faces.size()][]),
        faceCount);
  }
}

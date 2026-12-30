/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.graphics;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.graphics.Morton3D;
import org.dcp.entities.graphics.OctahedralNormal;
import org.dcp.entities.graphics.OctahedralNormalTransform;
import org.dcp.entities.graphics.SmallestThreeQuaternion;
import org.dcp.entities.graphics.SmallestThreeQuaternionTransform;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class Graphics3DTest {

  @Test
  public void testMortonEncodeDecodeAndSort() {
    final int[][] points = {
      {0, 0, 0},
      {1, 0, 0},
      {0, 1, 0},
      {0, 0, 1},
      {(1 << 21) - 1, (1 << 20) - 1, (1 << 19) - 1}
    };
    for (final int[] point : points) {
      final long code = Morton3D.encode(point[0], point[1], point[2]);
      assertArrayEquals(point, Morton3D.decode(code));
    }
    final int[] x = {3, 0, 1, 2};
    final int[] y = {0, 1, 0, 1};
    final int[] z = {0, 1, 2, 0};
    final int[] order = Morton3D.sortOrder(x, y, z);
    assertEquals(4, order.length);
    long previous = -1L;
    for (final int index : order) {
      final long code = Morton3D.encode(x[index], y[index], z[index]);
      assertTrue(code >= previous);
      previous = code;
    }
    assertArrayEquals(new int[0], Morton3D.sortOrder(new int[0], new int[0], new int[0]));
    expectIllegal(() -> Morton3D.encode(-1, 0, 0));
    expectIllegal(() -> Morton3D.encode(1 << 21, 0, 0));
    expectIllegal(() -> Morton3D.decode(-1L));
    expectIllegal(() -> Morton3D.sortOrder(null, new int[0], new int[0]));
    expectIllegal(() -> Morton3D.sortOrder(new int[1], new int[2], new int[1]));
  }

  @Test
  public void testSmallestThreeQuaternionAccuracy() {
    final float[][] quaternions = {
      {0.0f, 0.0f, 0.0f, 1.0f},
      {0.0f, 0.0f, 0.0f, -1.0f},
      {0.5f, 0.5f, 0.5f, 0.5f},
      {0.1f, -0.3f, 0.7f, -0.5f},
      {-0.7071f, 0.7071f, 0.0f, 0.0f},
      {0.0f, 0.0f, 0.999f, 0.04f}
    };
    for (final float[] q : quaternions) {
      final float norm = (float) Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);
      final int packed =
          SmallestThreeQuaternion.pack(q[0] / norm, q[1] / norm, q[2] / norm, q[3] / norm);
      final float[] unpacked = SmallestThreeQuaternion.unpack(packed);
      final float dot =
          Math.abs(
                  unpacked[0] * q[0] + unpacked[1] * q[1] + unpacked[2] * q[2] + unpacked[3] * q[3])
              / norm;
      assertTrue("Quaternion dot too low: " + dot, dot > 0.995f);
      final float unpackedNorm =
          (float)
              Math.sqrt(
                  unpacked[0] * unpacked[0]
                      + unpacked[1] * unpacked[1]
                      + unpacked[2] * unpacked[2]
                      + unpacked[3] * unpacked[3]);
      assertEquals(1.0f, unpackedNorm, 0.01f);
    }
    expectIllegal(() -> SmallestThreeQuaternion.pack(0.0f, 0.0f, 0.0f, 0.0f));
    expectIllegal(() -> SmallestThreeQuaternion.pack(Float.NaN, 0.0f, 0.0f, 1.0f));
  }

  @Test
  public void testOctahedralNormalAccuracy() {
    final float[][] normals = {
      {0.0f, 0.0f, 1.0f},
      {0.0f, 0.0f, -1.0f},
      {1.0f, 0.0f, 0.0f},
      {-1.0f, 0.0f, 0.0f},
      {0.0f, 1.0f, 0.0f},
      {0.0f, -1.0f, 0.0f},
      {0.48f, -0.64f, 0.6f},
      {-0.3f, 0.4f, -0.8660254f}
    };
    for (final float[] normal : normals) {
      final int packed = OctahedralNormal.pack(normal[0], normal[1], normal[2], 10);
      final float[] unpacked = OctahedralNormal.unpack(packed, 10);
      final float dot = unpacked[0] * normal[0] + unpacked[1] * normal[1] + unpacked[2] * normal[2];
      assertTrue("Normal dot too low: " + dot, dot > 0.999f);
    }
    final float[] zero = OctahedralNormal.unpack(OctahedralNormal.pack(0.0f, 0.0f, 0.0f, 10), 10);
    assertEquals(1.0f, zero[2], 0.01f);
    expectIllegal(() -> OctahedralNormal.pack(0.0f, 0.0f, 1.0f, 1));
    expectIllegal(() -> OctahedralNormal.unpack(0, 16));
    expectIllegal(() -> OctahedralNormal.pack(Float.NaN, 0.0f, 1.0f, 8));
  }

  @Test
  public void testTransformRoundTrips() {
    final float[][] quaternions = {
      {0.0f, 0.0f, 0.0f, 1.0f},
      {0.2f, -0.4f, 0.6f, 0.66f},
      {0.5f, 0.5f, 0.5f, 0.5f}
    };
    final byte[] quaternionBytes;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      for (final float[] q : quaternions) {
        for (final float value : q) {
          output.writeByte((Float.floatToRawIntBits(value) >>> 24) & 0xFF);
          output.writeByte((Float.floatToRawIntBits(value) >>> 16) & 0xFF);
          output.writeByte((Float.floatToRawIntBits(value) >>> 8) & 0xFF);
          output.writeByte(Float.floatToRawIntBits(value) & 0xFF);
        }
      }
      quaternionBytes = output.toByteArray();
    }
    final SmallestThreeQuaternionTransform quaternionTransform =
        new SmallestThreeQuaternionTransform();
    final byte[] packed;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      quaternionTransform.forward(
          output, new ByteArrayBitInputStream(quaternionBytes), (long) quaternions.length);
      packed = output.toByteArray();
    }
    assertEquals(quaternions.length * 4, packed.length);
    final byte[] restored;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      quaternionTransform.inverse(
          output, new ByteArrayBitInputStream(packed), (long) quaternions.length);
      restored = output.toByteArray();
    }
    org.junit.Assert.assertEquals(quaternionBytes.length, restored.length);
    for (int q = 0; q < quaternions.length; q++) {
      double dot = 0.0;
      for (int component = 0; component < 4; component++) {
        final int offset = q * 16 + component * 4;
        final int originalBits =
            ((quaternionBytes[offset] & 0xFF) << 24)
                | ((quaternionBytes[offset + 1] & 0xFF) << 16)
                | ((quaternionBytes[offset + 2] & 0xFF) << 8)
                | (quaternionBytes[offset + 3] & 0xFF);
        final int restoredBits =
            ((restored[offset] & 0xFF) << 24)
                | ((restored[offset + 1] & 0xFF) << 16)
                | ((restored[offset + 2] & 0xFF) << 8)
                | (restored[offset + 3] & 0xFF);
        dot +=
            (double) Float.intBitsToFloat(originalBits)
                * (double) Float.intBitsToFloat(restoredBits);
      }
      assertTrue("Transform quaternion dot too low: " + dot, Math.abs(dot) > 0.995);
    }

    final float[][] normals = {
      {0.0f, 0.0f, 1.0f}, {0.48f, -0.64f, 0.6f}, {-0.3f, 0.4f, -0.8660254f}
    };
    final byte[] normalBytes;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      for (final float[] normal : normals) {
        for (final float value : normal) {
          output.writeByte((Float.floatToRawIntBits(value) >>> 24) & 0xFF);
          output.writeByte((Float.floatToRawIntBits(value) >>> 16) & 0xFF);
          output.writeByte((Float.floatToRawIntBits(value) >>> 8) & 0xFF);
          output.writeByte(Float.floatToRawIntBits(value) & 0xFF);
        }
      }
      normalBytes = output.toByteArray();
    }
    final OctahedralNormalTransform normalTransform = new OctahedralNormalTransform();
    assertEquals(10, normalTransform.bitsPerComponent());
    final byte[] packedNormals;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      normalTransform.forward(
          output, new ByteArrayBitInputStream(normalBytes), (long) normals.length);
      packedNormals = output.toByteArray();
    }
    assertEquals(normals.length * 4, packedNormals.length);
    final byte[] restoredNormals;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      normalTransform.inverse(
          output, new ByteArrayBitInputStream(packedNormals), (long) normals.length);
      restoredNormals = output.toByteArray();
    }
    assertEquals(normalBytes.length, restoredNormals.length);
    for (int n = 0; n < normals.length; n++) {
      float dot = 0.0f;
      for (int component = 0; component < 3; component++) {
        final int offset = n * 12 + component * 4;
        dot += readFloat(normalBytes, offset) * readFloat(restoredNormals, offset);
      }
      assertTrue("Transform normal dot too low: " + dot, dot > 0.995f);
    }
  }

  private static float readFloat(final byte[] data, final int offset) {
    final int bits =
        ((data[offset] & 0xFF) << 24)
            | ((data[offset + 1] & 0xFF) << 16)
            | ((data[offset + 2] & 0xFF) << 8)
            | (data[offset + 3] & 0xFF);
    return Float.intBitsToFloat(bits);
  }
}

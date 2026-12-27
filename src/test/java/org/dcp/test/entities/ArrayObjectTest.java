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
package org.dcp.test.entities;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.Map;
import org.dcp.entities.array.Array;
import org.dcp.entities.array.IndexedArray;
import org.dcp.entities.array.SparseArray;
import org.dcp.entities.object.MapSerDe;
import org.dcp.entities.object.ObjectSerDe;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class ArrayObjectTest {

  private static UnsignedInteger u(final long value, final int bits) {
    return new UnsignedInteger(value, bits);
  }

  @Test
  public void testArray() {
    final Array<UnsignedInteger> array =
        new Array<>(new UnsignedInteger(8), u(1, 8), u(2, 8), u(255, 8));
    assertEquals(3, array.size());
    assertEquals(u(2, 8), array.get(1));
    final BitOutputStream output = new MockBitOutputStream();
    array.writeTo(output);
    final Array<UnsignedInteger> decoded =
        new Array<UnsignedInteger>(new UnsignedInteger(8))
            .readFrom(new MockBitInputStream(output.toString()));
    assertEquals(3, decoded.size());
    for (int index = 0; index < 3; index++) {
      assertEquals(array.get(index), decoded.get(index));
    }
  }

  @Test
  public void testIndexedArray() {
    final IndexedArray<UnsignedInteger> array = new IndexedArray<>(new UnsignedInteger(8));
    array.put(5, u(12, 8));
    array.put(2, u(34, 8));
    assertEquals(2, array.size());
    assertTrue(array.containsIndex(5));
    assertNull(array.get(3));
    final BitOutputStream output = new MockBitOutputStream();
    array.writeTo(output);
    final IndexedArray<UnsignedInteger> decoded =
        new IndexedArray<UnsignedInteger>(new UnsignedInteger(8))
            .readFrom(new MockBitInputStream(output.toString()));
    assertEquals(2, decoded.size());
    assertEquals(u(12, 8), decoded.get(5));
    assertEquals(u(34, 8), decoded.get(2));
    assertEquals(Arrays.asList(2, 5), new java.util.ArrayList<>(decoded.entries().keySet()));
  }

  @Test
  public void testSparseArray() {
    final UnsignedInteger defaultValue = u(0, 8);
    final SparseArray<UnsignedInteger> array =
        new SparseArray<>(new UnsignedInteger(8), 10, defaultValue);
    array.set(3, u(7, 8));
    array.set(5, defaultValue);
    array.set(9, u(255, 8));
    assertEquals(10, array.length());
    assertEquals(2, array.sparseSize());
    assertEquals(defaultValue, array.get(0));
    assertEquals(u(7, 8), array.get(3));
    final BitOutputStream output = new MockBitOutputStream();
    array.writeTo(output);
    final SparseArray<UnsignedInteger> decoded =
        new SparseArray<UnsignedInteger>(new UnsignedInteger(8))
            .readFrom(new MockBitInputStream(output.toString()));
    assertEquals(10, decoded.length());
    assertEquals(defaultValue, decoded.get(0));
    assertEquals(u(7, 8), decoded.get(3));
    assertEquals(u(255, 8), decoded.get(9));
    assertEquals(2, decoded.sparseSize());
  }

  @Test
  public void testMapSerDe() {
    final MapSerDe<UnsignedInteger, UnsignedInteger> map =
        new MapSerDe<>(new UnsignedInteger(8), new UnsignedInteger(8));
    map.put(u(1, 8), u(10, 8));
    map.put(u(2, 8), u(20, 8));
    assertEquals(2, map.size());
    assertEquals(u(10, 8), map.get(u(1, 8)));
    final BitOutputStream output = new MockBitOutputStream();
    map.writeTo(output);
    final MapSerDe<UnsignedInteger, UnsignedInteger> decoded =
        new MapSerDe<UnsignedInteger, UnsignedInteger>(
                new UnsignedInteger(8), new UnsignedInteger(8))
            .readFrom(new MockBitInputStream(output.toString()));
    assertEquals(2, decoded.size());
    assertEquals(u(10, 8), decoded.get(u(1, 8)));
    assertEquals(u(20, 8), decoded.get(u(2, 8)));
    for (final Map.Entry<UnsignedInteger, UnsignedInteger> entry : decoded.entrySet()) {
      assertTrue(entry.getKey().value() == 1 || entry.getKey().value() == 2);
    }
  }

  @Test
  public void testObjectSerDe() {
    final Object[] values = {
      null,
      Boolean.TRUE,
      Boolean.FALSE,
      Integer.valueOf(-123456),
      Long.valueOf(Long.MAX_VALUE),
      Double.valueOf(Math.PI),
      "hello object",
      new byte[] {1, 2, 3, (byte) 255}
    };
    for (final Object value : values) {
      final Object decoded = ObjectSerDe.decode(ObjectSerDe.encode(value));
      if (value instanceof byte[]) {
        assertArrayEquals((byte[]) value, (byte[]) decoded);
      } else {
        assertEquals(value, decoded);
      }
    }
    try {
      ObjectSerDe.encode(new Object());
      fail("Should reject unsupported object type");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      ObjectSerDe.decode(new byte[] {99});
      fail("Should reject unknown tag");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      ObjectSerDe.decode(new byte[] {5, 10, 0, 0, 0, 1});
      fail("Should reject truncated string");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

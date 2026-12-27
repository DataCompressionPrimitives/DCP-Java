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
package org.dcp.test.entities.iterator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.dcp.entities.iterator.InterleavingIterator;
import org.dcp.entities.iterator.SlurmIterator;
import org.dcp.entities.iterator.ZigZagIterator;
import org.junit.Test;

public class IteratorTest {

  @Test
  public void testZigZagIterator() {
    final ZigZagIterator iterator = new ZigZagIterator(8);
    final long[] expected = {0, -1, 1, -2, 2, -3, 3, -4};
    for (final long value : expected) {
      assertTrue(iterator.hasNext());
      assertEquals(Long.valueOf(value), iterator.next());
    }
    assertFalse(iterator.hasNext());

    final long[] values = {
      0, 1, -1, 2, -2, Long.MAX_VALUE, Long.MIN_VALUE, 123456789L, -123456789L
    };
    for (final long value : values) {
      assertEquals(value, ZigZagIterator.zigZagDecode(ZigZagIterator.zigZagEncode(value)));
    }
    assertEquals(0L, ZigZagIterator.zigZagEncode(0));
    assertEquals(1L, ZigZagIterator.zigZagEncode(-1));
    assertEquals(2L, ZigZagIterator.zigZagEncode(1));
    assertEquals(3L, ZigZagIterator.zigZagEncode(-2));
  }

  private static List<Integer> drain(final java.util.Iterator<Integer> iterator) {
    final List<Integer> values = new ArrayList<>();
    while (iterator.hasNext()) {
      values.add(iterator.next());
    }
    return values;
  }

  @Test
  public void testInterleavingIterator() {
    final List<Integer> first = Arrays.asList(1, 2, 3);
    final List<Integer> second = Arrays.asList(4, 5, 6, 7);
    final List<Integer> singleInterleaved =
        drain(new InterleavingIterator<Integer>(1, first, second));
    assertEquals(Arrays.asList(1, 4, 2, 5, 3, 6, 7), singleInterleaved);

    final List<Integer> third = Arrays.asList(8, 9, 10);
    final List<Integer> chunkedInterleaved =
        drain(new InterleavingIterator<Integer>(2, first, third));
    assertEquals(Arrays.asList(1, 2, 8, 9, 3, 10), chunkedInterleaved);

    final List<Integer> empty = new ArrayList<>();
    assertEquals(Arrays.asList(1, 2, 3), drain(new InterleavingIterator<Integer>(2, first, empty)));
  }

  @Test
  public void testSlurmIterator() {
    final int size = 10;
    final Set<Integer> visited = new HashSet<>();
    final SlurmIterator iterator = new SlurmIterator(size);
    int count = 0;
    while (iterator.hasNext()) {
      final int value = iterator.next();
      assertTrue(value >= 0 && value < size);
      assertTrue(visited.add(value));
      count++;
    }
    assertEquals(size, count);
    assertEquals(size, visited.size());

    final List<Integer> explicit = drain(new SlurmIterator(10, 3));
    assertEquals(Arrays.asList(0, 3, 6, 9, 2, 5, 8, 1, 4, 7), explicit);

    assertTrue(drain(new SlurmIterator(0)).isEmpty());
    assertFalse(new SlurmIterator(0).hasNext());
  }
}

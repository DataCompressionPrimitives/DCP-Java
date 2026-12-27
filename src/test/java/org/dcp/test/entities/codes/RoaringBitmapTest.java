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
package org.dcp.test.entities.codes;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.codes.RoaringBitmap;
import org.junit.Test;

public class RoaringBitmapTest {

  @Test
  public void testBasicOperations() {
    final RoaringBitmap bitmap = new RoaringBitmap();
    assertTrue(bitmap.isEmpty());
    assertEquals(0, bitmap.cardinality());
    bitmap.add(0);
    bitmap.add(65535);
    bitmap.add(65536);
    bitmap.add(-1); // 0xFFFFFFFF
    bitmap.add(65535); // duplicate
    assertEquals(4, bitmap.cardinality());
    assertTrue(bitmap.contains(0));
    assertTrue(bitmap.contains(65535));
    assertTrue(bitmap.contains(65536));
    assertTrue(bitmap.contains(-1));
    assertFalse(bitmap.contains(1));
    assertArrayEquals(new int[] {0, 65535, 65536, -1}, bitmap.toArray());
    assertTrue(bitmap.remove(65535));
    assertFalse(bitmap.remove(65535));
    assertEquals(3, bitmap.cardinality());
    bitmap.clear();
    assertTrue(bitmap.isEmpty());
  }

  @Test
  public void testContainerPromotionAndDemotion() {
    final RoaringBitmap bitmap = new RoaringBitmap();
    for (int value = 0; value < 5000; value++) {
      bitmap.add(value);
    }
    assertEquals(5000, bitmap.cardinality());
    assertTrue(bitmap.contains(4999));
    final byte[] encodedBitmap = bitmap.encode();
    final RoaringBitmap decodedBitmap = RoaringBitmap.decode(encodedBitmap);
    assertEquals(bitmap, decodedBitmap);
    assertEquals(5000, decodedBitmap.cardinality());

    for (int value = 0; value < 4900; value++) {
      assertTrue(bitmap.remove(value));
    }
    assertEquals(100, bitmap.cardinality());
    assertArrayEquals(
        new int[] {
          4900, 4901, 4902, 4903, 4904, 4905, 4906, 4907, 4908, 4909, 4910, 4911, 4912, 4913, 4914,
          4915, 4916, 4917, 4918, 4919, 4920, 4921, 4922, 4923, 4924, 4925, 4926, 4927, 4928, 4929,
          4930, 4931, 4932, 4933, 4934, 4935, 4936, 4937, 4938, 4939, 4940, 4941, 4942, 4943, 4944,
          4945, 4946, 4947, 4948, 4949, 4950, 4951, 4952, 4953, 4954, 4955, 4956, 4957, 4958, 4959,
          4960, 4961, 4962, 4963, 4964, 4965, 4966, 4967, 4968, 4969, 4970, 4971, 4972, 4973, 4974,
          4975, 4976, 4977, 4978, 4979, 4980, 4981, 4982, 4983, 4984, 4985, 4986, 4987, 4988, 4989,
          4990, 4991, 4992, 4993, 4994, 4995, 4996, 4997, 4998, 4999
        },
        bitmap.toArray());
    assertEquals(bitmap, RoaringBitmap.decode(bitmap.encode()));
  }

  @Test
  public void testSerializeDeserializeAllBoundaries() {
    final RoaringBitmap bitmap = new RoaringBitmap();
    final int[] values = {
      0, 1, 65535, 65536, 65537, 0x10000, 0x12345678, Integer.MIN_VALUE, Integer.MAX_VALUE, -1
    };
    for (final int value : values) {
      bitmap.add(value);
    }
    final byte[] encoded = bitmap.encode();
    final RoaringBitmap decoded = RoaringBitmap.decode(encoded);
    assertEquals(bitmap, decoded);
    assertEquals(bitmap.cardinality(), decoded.cardinality());
    assertArrayEquals(bitmap.toArray(), decoded.toArray());
  }

  @Test
  public void testBooleanOperations() {
    final RoaringBitmap first = new RoaringBitmap();
    final RoaringBitmap second = new RoaringBitmap();
    for (int value = 0; value < 100; value++) {
      first.add(value);
    }
    for (int value = 50; value < 150; value++) {
      second.add(value);
    }
    final RoaringBitmap union = copy(first);
    union.or(second);
    assertEquals(150, union.cardinality());
    assertTrue(union.contains(0));
    assertTrue(union.contains(149));

    final RoaringBitmap intersection = copy(first);
    intersection.and(second);
    assertEquals(50, intersection.cardinality());
    assertTrue(intersection.contains(50));
    assertTrue(intersection.contains(99));
    assertFalse(intersection.contains(100));

    final RoaringBitmap xor = copy(first);
    xor.xor(second);
    assertEquals(100, xor.cardinality());
    assertTrue(xor.contains(0));
    assertTrue(xor.contains(149));
    assertFalse(xor.contains(75));

    final RoaringBitmap largeFirst = new RoaringBitmap();
    final RoaringBitmap largeSecond = new RoaringBitmap();
    for (int value = 0; value < 6000; value++) {
      largeFirst.add(value);
    }
    for (int value = 3000; value < 9000; value++) {
      largeSecond.add(value);
    }
    final RoaringBitmap largeAnd = copy(largeFirst);
    largeAnd.and(largeSecond);
    assertEquals(3000, largeAnd.cardinality());
    assertTrue(largeAnd.contains(3000));
    assertTrue(largeAnd.contains(5999));
    assertFalse(largeAnd.contains(2999));
    assertFalse(largeAnd.contains(6000));
  }

  private static RoaringBitmap copy(final RoaringBitmap source) {
    final RoaringBitmap copy = new RoaringBitmap();
    for (final int value : source.toArray()) {
      copy.add(value);
    }
    return copy;
  }
}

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
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Random;
import org.dcp.entities.codes.CanonicalHuffman;
import org.dcp.entities.codes.CanonicalHuffmanCodec;
import org.junit.Test;

public class CanonicalHuffmanCodecTest {

  @Test
  public void testCanonicalHuffmanRoundTripAndCompression() {
    final byte[][] inputs = {
      new byte[0],
      new byte[] {42},
      "canonical huffman canonical huffman canonical huffman".getBytes(),
      new byte[256]
    };
    for (int index = 0; index < 256; index++) inputs[3][index] = (byte) index;
    for (final byte[] input : inputs) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new CanonicalHuffmanCodec(), input));
    }
    final byte[] repeated = new byte[4000];
    java.util.Arrays.fill(repeated, (byte) 'z');
    final byte[] encoded = CodecTestSupport.encode(new CanonicalHuffmanCodec(), repeated);
    assertTrue(encoded.length < repeated.length / 5);
    assertArrayEquals(
        repeated, CodecTestSupport.decode(new CanonicalHuffmanCodec(), encoded, repeated.length));
  }

  @Test
  public void testCanonicalTableValidation() {
    final CanonicalHuffman.Table table =
        CanonicalHuffman.build(new int[] {1, 2, 3}, new long[] {5, 1, 1}, 16);
    assertTrue(table.codeLength(1) <= table.codeLength(2));
    assertTrue(table.codeLength(2) == table.codeLength(3));
    assertTrue(table.maximumLength() <= 16);
    try {
      CanonicalHuffman.fromCodeLengths(new int[] {1, 2, 3}, new int[] {1, 1, 1});
      fail("Should reject full prefix table with an extra symbol");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      CanonicalHuffman.build(new int[] {1, 2}, new long[] {1, 1, 1}, 16);
      fail("Should reject mismatched symbol/weight arrays");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final Random random = new Random(7);
    final byte[] data = new byte[512];
    random.nextBytes(data);
    assertArrayEquals(data, CodecTestSupport.roundTrip(new CanonicalHuffmanCodec(), data));
  }
}

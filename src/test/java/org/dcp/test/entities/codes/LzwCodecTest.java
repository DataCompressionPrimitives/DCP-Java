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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.codes.LzwCodec;
import org.dcp.entities.symbol.Trie;
import org.junit.Test;

public class LzwCodecTest {

  @Test
  public void testLzwRoundTripAndCompression() {
    final byte[][] inputs = {
      new byte[0],
      "TOBEORNOTTOBEORTOBEORNOT".getBytes(StandardCharsets.US_ASCII),
      "abracadabra abracadabra abracadabra".getBytes(StandardCharsets.US_ASCII),
      new byte[256],
      new byte[4096]
    };
    for (int index = 0; index < 256; index++) inputs[3][index] = (byte) index;
    for (int index = 0; index < inputs[4].length; index++) {
      inputs[4][index] = (byte) ((index * 31 + 7) & 0xFF);
    }
    for (final byte[] input : inputs) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new LzwCodec(), input));
    }
    final byte[] repeated = new byte[20000];
    java.util.Arrays.fill(repeated, (byte) 'a');
    final byte[] encoded = CodecTestSupport.encode(new LzwCodec(), repeated);
    assertTrue(encoded.length < repeated.length / 15);
    assertArrayEquals(repeated, CodecTestSupport.decode(new LzwCodec(), encoded, repeated.length));
  }

  @Test
  public void testGenericTrieLookup() {
    final Trie<Integer> trie = new Trie<>();
    final Integer[] ab = {1, 2};
    final Integer[] abcd = {1, 2, 3, 4};
    final Integer[] input = {1, 2, 3, 4, 5, 6};
    trie.insert(ab, 2, 7);
    trie.insert(abcd, 4, 9);
    assertEquals(4, trie.longestPrefixLength(input, 0));
    assertEquals(7, trie.codeFor(input, 2));
    assertEquals(9, trie.codeFor(input, 4));
    assertEquals(-1, trie.codeFor(input, 3));
    trie.clear();
    assertEquals(-1, trie.codeFor(input, 2));
  }

  @Test
  public void testDictionaryFullResetRoundTrip() {
    final byte[] input = new byte[20000];
    int state = 17;
    for (int index = 0; index < input.length; index++) {
      state = (state * 1103515245 + 12345) & 0x7FFFFFFF;
      input[index] = (byte) ((state >>> 16) & 0xFF);
    }
    final byte[] encoded = CodecTestSupport.encode(new LzwCodec(), input);
    assertArrayEquals(input, CodecTestSupport.decode(new LzwCodec(), encoded, input.length));
  }
}

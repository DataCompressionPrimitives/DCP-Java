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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.NgramCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.junit.Test;

public class DictionaryCodecTest {

  private static byte[][] inputs() {
    final byte[] allBytes = new byte[256];
    for (int index = 0; index < 256; index++) allBytes[index] = (byte) index;
    final byte[] pattern = new byte[2048];
    for (int index = 0; index < pattern.length; index++) {
      pattern[index] = (byte) ("abcde".charAt(index % 5));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 'q');
    return new byte[][] {
      "Dictionary encoding: BPE, n-gram, LZ, Snappy, Zstandard, Brotli."
          .getBytes(StandardCharsets.UTF_8),
      "abracadabra abracadabra abracadabra".getBytes(StandardCharsets.UTF_8),
      new byte[0],
      new byte[] {7},
      allBytes,
      pattern,
      repeated
    };
  }

  @Test
  public void testBpeRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, BpeCodec.decode(BpeCodec.encode(input)));
    }
    final byte[] repeated = new byte[4096];
    Arrays.fill(repeated, (byte) 'a');
    final byte[] encoded = BpeCodec.encode(repeated);
    assertArrayEquals(repeated, BpeCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 4);
  }

  @Test
  public void testNgramRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, NgramCodec.decode(NgramCodec.encode(input)));
    }
    final byte[] repeated = new byte[5000];
    Arrays.fill(repeated, (byte) 'z');
    final byte[] encoded = NgramCodec.encode(repeated, 4);
    assertArrayEquals(repeated, NgramCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 4);
  }

  @Test
  public void testLzRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, LzCodec.decode(LzCodec.encode(input)));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 'r');
    final byte[] encoded = LzCodec.encode(repeated);
    assertArrayEquals(repeated, LzCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 10);
  }

  @Test
  public void testSnappyRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, SnappyCodec.decode(SnappyCodec.encode(input)));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 's');
    final byte[] encoded = SnappyCodec.encode(repeated);
    assertArrayEquals(repeated, SnappyCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 10);
  }

  @Test
  public void testZstandardRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, ZstandardCodec.decode(ZstandardCodec.encode(input)));
    }
    final byte[] repeated = new byte[20000];
    Arrays.fill(repeated, (byte) 'w');
    final byte[] encoded = ZstandardCodec.encode(repeated);
    assertArrayEquals(repeated, ZstandardCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 100);
  }

  @Test
  public void testBrotliRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, BrotliCodec.decode(BrotliCodec.encode(input)));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 'b');
    final byte[] encoded = BrotliCodec.encode(repeated);
    assertArrayEquals(repeated, BrotliCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 10);
  }
}

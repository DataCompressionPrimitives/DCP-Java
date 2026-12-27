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
      assertArrayEquals(input, CodecTestSupport.roundTrip(new BpeCodec(), input));
    }
    final byte[] repeated = new byte[4096];
    Arrays.fill(repeated, (byte) 'a');
    final byte[] encoded = CodecTestSupport.encode(new BpeCodec(), repeated);
    assertArrayEquals(repeated, CodecTestSupport.decode(new BpeCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 4);
  }

  @Test
  public void testNgramRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new NgramCodec(), input));
    }
    final byte[] repeated = new byte[5000];
    Arrays.fill(repeated, (byte) 'z');
    final byte[] encoded = CodecTestSupport.encode(new NgramCodec(4), repeated);
    assertArrayEquals(
        repeated, CodecTestSupport.decode(new NgramCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 4);
  }

  @Test
  public void testLzRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new LzCodec(), input));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 'r');
    final byte[] encoded = CodecTestSupport.encode(new LzCodec(), repeated);
    assertArrayEquals(repeated, CodecTestSupport.decode(new LzCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 10);
  }

  @Test
  public void testSnappyRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new SnappyCodec(), input));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 's');
    final byte[] encoded = CodecTestSupport.encode(new SnappyCodec(), repeated);
    assertArrayEquals(
        repeated, CodecTestSupport.decode(new SnappyCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 10);
  }

  @Test
  public void testZstandardRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new ZstandardCodec(), input));
    }
    final byte[] repeated = new byte[20000];
    Arrays.fill(repeated, (byte) 'w');
    final byte[] encoded = CodecTestSupport.encode(new ZstandardCodec(), repeated);
    assertArrayEquals(
        repeated, CodecTestSupport.decode(new ZstandardCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 100);
  }

  @Test
  public void testBrotliRoundTripAndCompression() {
    for (final byte[] input : inputs()) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new BrotliCodec(), input));
    }
    final byte[] repeated = new byte[10000];
    Arrays.fill(repeated, (byte) 'b');
    final byte[] encoded = CodecTestSupport.encode(new BrotliCodec(), repeated);
    assertArrayEquals(
        repeated, CodecTestSupport.decode(new BrotliCodec(), encoded, repeated.length));
    assertTrue(encoded.length < repeated.length / 10);
  }
}

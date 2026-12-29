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
import org.dcp.entities.codes.AdaptiveHuffmanCodec;
import org.dcp.entities.codes.InterleavedAnsCodec;
import org.junit.Test;

public class OptionalCodecsTest {

  @Test
  public void testAdaptiveHuffmanRoundTripAndCompression() {
    final byte[] input = new byte[600];
    java.util.Arrays.fill(input, (byte) 'A');
    for (int index = 0; index < 10; index++) input[index * 53] = (byte) ('B' + index % 3);
    final byte[] encoded = CodecTestSupport.encode(new AdaptiveHuffmanCodec(), input);
    assertArrayEquals(
        input, CodecTestSupport.decode(new AdaptiveHuffmanCodec(), encoded, input.length));
    assertTrue(encoded.length < input.length / 4);
    assertArrayEquals(
        new byte[0], CodecTestSupport.roundTrip(new AdaptiveHuffmanCodec(), new byte[0]));
  }

  @Test
  public void testInterleavedAnsLanesRoundTrip() {
    final StringBuilder builder = new StringBuilder();
    for (int repeat = 0; repeat < 80; repeat++) {
      builder.append("interleaved rANS multi-state compression ");
    }
    final byte[] input = builder.toString().getBytes(StandardCharsets.UTF_8);
    final byte[] allBytes = new byte[1024];
    for (int index = 0; index < allBytes.length; index++) allBytes[index] = (byte) (index % 256);
    for (final int lanes : new int[] {1, 2, 4}) {
      final InterleavedAnsCodec codec = new InterleavedAnsCodec(lanes);
      final byte[] encoded = CodecTestSupport.encode(codec, input);
      assertArrayEquals(
          input, CodecTestSupport.decode(new InterleavedAnsCodec(lanes), encoded, input.length));
      assertArrayEquals(
          allBytes, CodecTestSupport.roundTrip(new InterleavedAnsCodec(lanes), allBytes));
      assertArrayEquals(
          new byte[0], CodecTestSupport.roundTrip(new InterleavedAnsCodec(lanes), new byte[0]));
    }
  }
}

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
import static org.junit.Assert.fail;

import java.util.Arrays;
import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.entities.codes.TansCodec;
import org.junit.Test;

public class TansCodecTest {

  private static byte[][] samples() {
    final byte[] skewed = new byte[4096];
    for (int index = 0; index < skewed.length; index++) {
      skewed[index] = (byte) (index % 7 == 0 ? 3 : (index % 97 == 0 ? 11 : 0));
    }
    final byte[] uniform = new byte[4096];
    for (int index = 0; index < uniform.length; index++) {
      uniform[index] = (byte) (index & 0xFF);
    }
    final byte[] allBytes = new byte[256];
    for (int index = 0; index < allBytes.length; index++) allBytes[index] = (byte) index;
    return new byte[][] {
      new byte[0], new byte[] {42}, new byte[] {7, 7, 7, 7}, skewed, uniform, allBytes
    };
  }

  @Test
  public void testRoundTripBothSpreadModes() {
    for (final TansCodec.SpreadMode mode : TansCodec.SpreadMode.values()) {
      final TansCodec codec = new TansCodec(mode);
      assertEquals(mode, codec.spreadMode());
      assertTrue(codec instanceof BufferingBitStreamCodec);
      for (final byte[] input : samples()) {
        CodecTestSupport.assertLosslessRoundTrip(codec, input);
      }
    }
  }

  @Test
  public void testStreamingHintAndBufferingMarker() {
    final TansCodec codec = new TansCodec();
    final byte[] input = "tabled ANS streaming test input".getBytes();
    final byte[] encoded = CodecTestSupport.encode(codec, input);
    assertArrayEquals(input, CodecTestSupport.decode(codec, encoded, input.length));
    // Truncated header/payload rejection.
    try {
      CodecTestSupport.decode(codec, Arrays.copyOf(encoded, 1), input.length);
      fail("Expected truncated tANS stream rejection.");
    } catch (final IllegalArgumentException expected) {
      // Expected.
    }
    try {
      final byte[] corrupted = encoded.clone();
      corrupted[0] = 0x7F;
      corrupted[1] = (byte) 0xFF;
      CodecTestSupport.decode(codec, corrupted, input.length);
      fail("Expected invalid tANS frequency header rejection.");
    } catch (final IllegalArgumentException expected) {
      // Expected.
    }
  }

  @Test
  public void testValidation() {
    try {
      new TansCodec(null);
      fail("Expected null spread mode rejection.");
    } catch (final IllegalArgumentException expected) {
      // Expected.
    }
    final TansCodec codec = new TansCodec();
    try (org.dcp.io.impl.ByteArrayBitOutputStream output =
        new org.dcp.io.impl.ByteArrayBitOutputStream()) {
      try {
        codec.encodeTo(output, new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), -1L);
        fail("Expected negative hint rejection.");
      } catch (final IllegalArgumentException expected) {
        // Expected.
      }
      try {
        codec.encodeTo(
            output,
            new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]),
            (long) java.lang.Integer.MAX_VALUE + 1L);
        fail("Expected oversized hint rejection.");
      } catch (final IllegalArgumentException expected) {
        // Expected.
      }
    }
  }
}

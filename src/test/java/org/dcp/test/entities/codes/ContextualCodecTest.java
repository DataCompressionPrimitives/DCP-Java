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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.dcp.entities.codes.AcbCodec;
import org.dcp.entities.codes.BurrowsWheelerCodec;
import org.dcp.entities.codes.CabacCodec;
import org.dcp.entities.codes.CtwCodec;
import org.dcp.entities.codes.DmcCodec;
import org.dcp.entities.codes.PpmCodec;
import org.junit.Test;

public class ContextualCodecTest {

  private static byte[][] moderateInputs() {
    final byte[] allBytes = new byte[256];
    for (int index = 0; index < 256; index++) allBytes[index] = (byte) index;
    final byte[] pattern = new byte[3000];
    for (int index = 0; index < pattern.length; index++) {
      pattern[index] = (byte) ((index * 17 + 3) & 0xFF);
    }
    final byte[] skewed = new byte[4000];
    Arrays.fill(skewed, (byte) 'a');
    for (int index = 0; index < 40; index++) {
      skewed[index * 97] = (byte) ('b' + (index % 4));
    }
    return new byte[][] {
      "Contextual coding: CABAC, BWT, ACB, DMC, CTW and PPM!".getBytes(StandardCharsets.UTF_8),
      "abracadabra abracadabra abracadabra".getBytes(StandardCharsets.UTF_8),
      new byte[0],
      new byte[] {42},
      allBytes,
      pattern,
      skewed
    };
  }

  @Test
  public void testBwtKnownVectorsAndRoundTrip() {
    final BurrowsWheelerCodec.Result banana =
        BurrowsWheelerCodec.forward("banana".getBytes(StandardCharsets.UTF_8));
    assertEquals("nnbaaa", new String(banana.lastColumn, StandardCharsets.UTF_8));
    assertEquals(3, banana.primaryIndex);
    assertEquals(
        "banana",
        new String(
            BurrowsWheelerCodec.inverse(banana.lastColumn, banana.primaryIndex),
            StandardCharsets.UTF_8));

    for (final byte[] input : moderateInputs()) {
      final byte[] encoded = BurrowsWheelerCodec.encode(input);
      assertArrayEquals(input, BurrowsWheelerCodec.decode(encoded));
    }
    assertArrayEquals(
        new byte[0], BurrowsWheelerCodec.decode(BurrowsWheelerCodec.encode(new byte[0])));
  }

  @Test
  public void testCabacRoundTripAndCompression() {
    for (final byte[] input : moderateInputs()) {
      assertArrayEquals(input, CabacCodec.decode(CabacCodec.encode(input)));
    }
    final byte[] skewed = new byte[10000];
    Arrays.fill(skewed, (byte) 'A');
    for (int index = 0; index < 50; index++) {
      skewed[index * 197] = (byte) ('B' + (index % 3));
    }
    final byte[] encoded = CabacCodec.encode(skewed);
    assertArrayEquals(skewed, CabacCodec.decode(encoded));
    assertTrue(encoded.length < skewed.length / 4);
  }

  @Test
  public void testAcbRoundTripAndCompression() {
    for (final byte[] input : moderateInputs()) {
      assertArrayEquals(input, AcbCodec.decode(AcbCodec.encode(input)));
    }
    final byte[] repeated = new byte[5000];
    Arrays.fill(repeated, (byte) 'x');
    final byte[] encoded = AcbCodec.encode(repeated);
    assertArrayEquals(repeated, AcbCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 2);
  }

  @Test
  public void testDmcRoundTripAndCompression() {
    for (final byte[] input : moderateInputs()) {
      assertArrayEquals(input, DmcCodec.decode(DmcCodec.encode(input)));
    }
    final byte[] repeated = new byte[20000];
    Arrays.fill(repeated, (byte) 'z');
    final byte[] encoded = DmcCodec.encode(repeated);
    assertArrayEquals(repeated, DmcCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 4);
  }

  @Test
  public void testPpmRoundTripAndCompression() {
    for (final byte[] input : moderateInputs()) {
      assertArrayEquals(input, PpmCodec.decode(PpmCodec.encode(input)));
    }
    final byte[] text =
        ("Data compression primitives: prediction by partial matching. "
                + "Prediction by partial matching uses contexts. "
                + "Contexts up to order five with escape method C. ")
            .getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = PpmCodec.encode(text);
    assertArrayEquals(text, PpmCodec.decode(encoded));
    assertTrue(encoded.length < text.length);
  }

  @Test
  public void testCtwRoundTripAndCompression() {
    final byte[][] inputs = {
      "Context tree weighting works on bits.".getBytes(StandardCharsets.UTF_8),
      new byte[0],
      new byte[] {1, 2, 3},
      new byte[512]
    };
    Arrays.fill(inputs[3], (byte) 'q');
    for (final byte[] input : inputs) {
      for (final int depth : new int[] {4, 8}) {
        final byte[] encoded = CtwCodec.encode(input, depth);
        assertArrayEquals(input, CtwCodec.decode(encoded));
      }
    }
    final byte[] repeated = new byte[2000];
    Arrays.fill(repeated, (byte) 'm');
    final byte[] encoded = CtwCodec.encode(repeated, 8);
    assertArrayEquals(repeated, CtwCodec.decode(encoded));
    assertTrue(encoded.length < repeated.length / 2);
  }
}

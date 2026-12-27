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
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.RangeCodec;
import org.junit.Test;

public class RangeAnsCodecTest {

  private static byte[][] testInputs() {
    final byte[] allBytes = new byte[256 * 4];
    for (int index = 0; index < allBytes.length; index++) {
      allBytes[index] = (byte) (index % 256);
    }
    final byte[] pattern = new byte[5000];
    for (int index = 0; index < pattern.length; index++) {
      pattern[index] = (byte) ((index * 17 + 3) & 0xFF);
    }
    final byte[] skewed = new byte[60000];
    Arrays.fill(skewed, (byte) 'a');
    for (int index = 0; index < 300; index++) {
      skewed[index * 173] = (byte) ('b' + (index % 5));
    }
    return new byte[][] {
      "Hello, range and ANS coding!".getBytes(StandardCharsets.UTF_8),
      "abracadabra abracadabra abracadabra".getBytes(StandardCharsets.UTF_8),
      new byte[0],
      new byte[1],
      allBytes,
      pattern,
      skewed
    };
  }

  @Test
  public void testRangeRoundTrip() {
    for (final byte[] input : testInputs()) {
      final byte[] encoded = RangeCodec.encode(input);
      assertArrayEquals(input, RangeCodec.decode(encoded));
    }
  }

  @Test
  public void testRangeCompression() {
    final byte[] input = new byte[100000];
    Arrays.fill(input, (byte) 'A');
    for (int index = 0; index < 600; index++) {
      input[index * 149] = (byte) ('B' + (index % 4));
    }
    final byte[] encoded = RangeCodec.encode(input);
    assertArrayEquals(input, RangeCodec.decode(encoded));
    assertTrue(encoded.length < input.length / 10);

    final byte[] longRun = new byte[70000];
    Arrays.fill(longRun, (byte) 7);
    assertArrayEquals(longRun, RangeCodec.decode(RangeCodec.encode(longRun)));
  }

  @Test
  public void testAnsRoundTrip() {
    for (final byte[] input : testInputs()) {
      final byte[] encoded = AnsCodec.encode(input);
      assertArrayEquals(input, AnsCodec.decode(encoded));
    }
  }

  @Test
  public void testAnsCompression() {
    final byte[] input = new byte[100000];
    Arrays.fill(input, (byte) 'A');
    for (int index = 0; index < 600; index++) {
      input[index * 149] = (byte) ('B' + (index % 4));
    }
    final byte[] encoded = AnsCodec.encode(input);
    assertArrayEquals(input, AnsCodec.decode(encoded));
    assertTrue(encoded.length < input.length / 10);
  }

  @Test
  public void testAnsSingleSymbol() {
    final byte[] input = new byte[5000];
    Arrays.fill(input, (byte) 0); // present symbol is 0
    final byte[] encoded = AnsCodec.encode(input);
    assertArrayEquals(input, AnsCodec.decode(encoded));
    assertTrue(encoded.length < 20);
  }
}

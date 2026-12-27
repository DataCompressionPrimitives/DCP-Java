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
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.dcp.entities.codes.ArithmeticCodec;
import org.dcp.entities.codes.TunstallCodec;
import org.junit.Test;

public class TunstallArithmeticTest {

  @Test
  public void testTunstallEmpty() {
    assertArrayEquals(new byte[0], TunstallCodec.decode(TunstallCodec.encode(new byte[0])));
  }

  @Test
  public void testTunstallSingleSymbol() {
    final byte[] input = new byte[2000];
    Arrays.fill(input, (byte) 'A');
    final byte[] encoded = TunstallCodec.encode(input, 8);
    assertArrayEquals(input, TunstallCodec.decode(encoded));
    assertTrue(encoded.length < input.length);
  }

  @Test
  public void testTunstallTextRoundTrip() {
    final byte[] input =
        "Data compression primitives: Tunstall coding builds a phrase dictionary. "
            .getBytes(StandardCharsets.UTF_8);
    for (final int codeBits : new int[] {8, 9, 10}) {
      final byte[] encoded = TunstallCodec.encode(input, codeBits);
      assertArrayEquals(input, TunstallCodec.decode(encoded));
    }
  }

  @Test
  public void testTunstallAllBytes() {
    final byte[] input = new byte[256 * 3];
    for (int index = 0; index < input.length; index++) {
      input[index] = (byte) (index % 256);
    }
    final byte[] encoded = TunstallCodec.encode(input, 8);
    assertArrayEquals(input, TunstallCodec.decode(encoded));
  }

  @Test
  public void testTunstallInvalid() {
    try {
      TunstallCodec.encode(new byte[] {0, 1, 2, 3}, 1);
      fail("Should reject alphabet larger than code capacity");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      TunstallCodec.decode(new byte[] {1});
      fail("Should reject short encoded data");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testArithmeticEmpty() {
    assertArrayEquals(new byte[0], ArithmeticCodec.decode(ArithmeticCodec.encode(new byte[0])));
  }

  @Test
  public void testArithmeticRoundTrip() {
    final byte[][] inputs = {
      "Hello, arithmetic coding!".getBytes(StandardCharsets.UTF_8),
      "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
          .getBytes(StandardCharsets.UTF_8),
      "abracadabra abracadabra abracadabra".getBytes(StandardCharsets.UTF_8),
      new byte[256 * 4],
      new byte[1000]
    };
    for (int index = 0; index < 256 * 4; index++) {
      inputs[3][index] = (byte) (index % 256);
    }
    for (int index = 0; index < inputs[4].length; index++) {
      inputs[4][index] = (byte) ((index * 31 + 7) & 0xFF);
    }
    for (final byte[] input : inputs) {
      final byte[] encoded = ArithmeticCodec.encode(input);
      assertArrayEquals(input, ArithmeticCodec.decode(encoded));
    }
  }

  @Test
  public void testArithmeticCompressionAndRescale() {
    final byte[] input = new byte[100000];
    Arrays.fill(input, (byte) 'A');
    for (int index = 0; index < 500; index++) {
      input[index * 199] = (byte) ('B' + (index % 3));
    }
    final byte[] encoded = ArithmeticCodec.encode(input);
    assertArrayEquals(input, ArithmeticCodec.decode(encoded));
    assertTrue(encoded.length < input.length / 10);

    final byte[] longRun = new byte[70000];
    Arrays.fill(longRun, (byte) 0);
    assertArrayEquals(longRun, ArithmeticCodec.decode(ArithmeticCodec.encode(longRun)));
  }
}

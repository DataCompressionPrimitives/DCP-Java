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
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.entities.codes.ShannonFanoCodec;
import org.junit.Test;

public class PrefixCodecTest {

  private static byte[] bytes(final String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  @Test
  public void testEmptyInput() {
    for (final byte[] encoded :
        new byte[][] {HuffmanCodec.encode(new byte[0]), ShannonFanoCodec.encode(new byte[0])}) {
      assertArrayEquals(new byte[0], HuffmanCodec.decode(encoded));
      assertArrayEquals(new byte[0], ShannonFanoCodec.decode(encoded));
    }
  }

  @Test
  public void testSingleSymbol() {
    final byte[] input = new byte[1000];
    Arrays.fill(input, (byte) 'A');
    final byte[] huffmanEncoded = HuffmanCodec.encode(input);
    final byte[] shannonEncoded = ShannonFanoCodec.encode(input);
    assertArrayEquals(input, HuffmanCodec.decode(huffmanEncoded));
    assertArrayEquals(input, ShannonFanoCodec.decode(shannonEncoded));
    assertTrue(huffmanEncoded.length < input.length);
    assertTrue(shannonEncoded.length < input.length);
  }

  @Test
  public void testTextRoundTripAndCompression() {
    final byte[] input =
        bytes(
            "Data compression primitives make large data systems practical. "
                + "Data compression primitives are reusable and readable. "
                + "aaaaaaaaaaaaaaaabbbbbbbbccccddeefg");
    final byte[] huffmanEncoded = HuffmanCodec.encode(input);
    final byte[] shannonEncoded = ShannonFanoCodec.encode(input);
    assertArrayEquals(input, HuffmanCodec.decode(huffmanEncoded));
    assertArrayEquals(input, ShannonFanoCodec.decode(shannonEncoded));
    assertTrue(huffmanEncoded.length < input.length);
    assertTrue(shannonEncoded.length < input.length);
  }

  @Test
  public void testAllByteValues() {
    final byte[] input = new byte[256 * 7];
    for (int index = 0; index < input.length; index++) {
      input[index] = (byte) (index % 256);
    }
    assertArrayEquals(input, HuffmanCodec.decode(HuffmanCodec.encode(input)));
    assertArrayEquals(input, ShannonFanoCodec.decode(ShannonFanoCodec.encode(input)));
  }

  @Test
  public void testSkewedData() {
    final byte[] input = new byte[5000];
    Arrays.fill(input, (byte) 0);
    for (int index = 0; index < 50; index++) {
      input[index * 97] = (byte) (index % 5 + 1);
    }
    final byte[] huffmanEncoded = HuffmanCodec.encode(input);
    final byte[] shannonEncoded = ShannonFanoCodec.encode(input);
    assertArrayEquals(input, HuffmanCodec.decode(huffmanEncoded));
    assertArrayEquals(input, ShannonFanoCodec.decode(shannonEncoded));
    assertTrue(huffmanEncoded.length < input.length / 4);
    assertTrue(shannonEncoded.length < input.length / 4);
  }
}

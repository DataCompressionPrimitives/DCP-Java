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
    assertArrayEquals(new byte[0], CodecTestSupport.roundTrip(new HuffmanCodec(), new byte[0]));
    assertArrayEquals(new byte[0], CodecTestSupport.roundTrip(new ShannonFanoCodec(), new byte[0]));
  }

  @Test
  public void testSingleSymbol() {
    final byte[] input = new byte[1000];
    Arrays.fill(input, (byte) 'A');
    final byte[] huffmanEncoded = CodecTestSupport.encode(new HuffmanCodec(), input);
    final byte[] shannonEncoded = CodecTestSupport.encode(new ShannonFanoCodec(), input);
    assertArrayEquals(
        input, CodecTestSupport.decode(new HuffmanCodec(), huffmanEncoded, input.length));
    assertArrayEquals(
        input, CodecTestSupport.decode(new ShannonFanoCodec(), shannonEncoded, input.length));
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
    final byte[] huffmanEncoded = CodecTestSupport.encode(new HuffmanCodec(), input);
    final byte[] shannonEncoded = CodecTestSupport.encode(new ShannonFanoCodec(), input);
    assertArrayEquals(
        input, CodecTestSupport.decode(new HuffmanCodec(), huffmanEncoded, input.length));
    assertArrayEquals(
        input, CodecTestSupport.decode(new ShannonFanoCodec(), shannonEncoded, input.length));
    assertTrue(huffmanEncoded.length < input.length);
    assertTrue(shannonEncoded.length < input.length);
  }

  @Test
  public void testAllByteValues() {
    final byte[] input = new byte[256 * 7];
    for (int index = 0; index < input.length; index++) {
      input[index] = (byte) (index % 256);
    }
    assertArrayEquals(input, CodecTestSupport.roundTrip(new HuffmanCodec(), input));
    assertArrayEquals(input, CodecTestSupport.roundTrip(new ShannonFanoCodec(), input));
  }

  @Test
  public void testSkewedData() {
    final byte[] input = new byte[5000];
    Arrays.fill(input, (byte) 0);
    for (int index = 0; index < 50; index++) {
      input[index * 97] = (byte) (index % 5 + 1);
    }
    final byte[] huffmanEncoded = CodecTestSupport.encode(new HuffmanCodec(), input);
    final byte[] shannonEncoded = CodecTestSupport.encode(new ShannonFanoCodec(), input);
    assertArrayEquals(
        input, CodecTestSupport.decode(new HuffmanCodec(), huffmanEncoded, input.length));
    assertArrayEquals(
        input, CodecTestSupport.decode(new ShannonFanoCodec(), shannonEncoded, input.length));
    assertTrue(huffmanEncoded.length < input.length / 4);
    assertTrue(shannonEncoded.length < input.length / 4);
  }
}

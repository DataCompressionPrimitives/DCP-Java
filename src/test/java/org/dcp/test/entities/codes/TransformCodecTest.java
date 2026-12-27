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
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.codes.DeltaCodec;
import org.dcp.entities.codes.MoveToFrontCodec;
import org.dcp.entities.codes.RunLengthCodec;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class TransformCodecTest {

  @Test
  public void testDeltaTransform() {
    final long[] values = {100, 103, 100, 50, -25, -25, 0};
    final long[] deltas = DeltaCodec.encode(values);
    assertArrayEquals(new long[] {100, 3, -3, -50, -75, 0, 25}, deltas);
    assertArrayEquals(values, DeltaCodec.decode(deltas));
    assertArrayEquals(new long[0], DeltaCodec.decode(DeltaCodec.encode(new long[0])));
  }

  @Test
  public void testDeltaBitStream() {
    final long[] values = {100, 103, 100, 50, -25, -25, 0};
    final BitOutputStream output = new MockBitOutputStream();
    DeltaCodec.writeTo(output, values, 10);
    final long[] decoded = DeltaCodec.readFrom(new MockBitInputStream(output.toString()), 10);
    assertArrayEquals(values, decoded);
  }

  @Test
  public void testDeltaInvalid() {
    try {
      DeltaCodec.encode(new long[] {Long.MAX_VALUE, -2});
      fail("Should reject overflowing delta");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      DeltaCodec.writeTo(new MockBitOutputStream(), new long[] {1}, 0);
      fail("Should reject invalid width");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testRunLengthCodec() {
    final byte[] input = "aaaaabbbccd".getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = RunLengthCodec.encode(input);
    assertArrayEquals(input, RunLengthCodec.decode(encoded));
    assertEquals(3 * 4, encoded.length);

    final byte[] empty = new byte[0];
    assertArrayEquals(empty, RunLengthCodec.decode(RunLengthCodec.encode(empty)));

    final byte[] longRun = new byte[70000];
    java.util.Arrays.fill(longRun, (byte) 'x');
    final byte[] longEncoded = RunLengthCodec.encode(longRun);
    assertArrayEquals(longRun, RunLengthCodec.decode(longEncoded));
    assertEquals(3 * 2, longEncoded.length);

    final byte[] allBytes = new byte[256];
    for (int index = 0; index < 256; index++) allBytes[index] = (byte) index;
    assertArrayEquals(allBytes, RunLengthCodec.decode(RunLengthCodec.encode(allBytes)));
  }

  @Test
  public void testRunLengthInvalid() {
    try {
      RunLengthCodec.decode(new byte[] {1, 0});
      fail("Should reject non-multiple length");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      RunLengthCodec.decode(new byte[] {1, 0, 0});
      fail("Should reject zero run length");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testMoveToFront() {
    final byte[] input = "banana".getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = MoveToFrontCodec.encode(input);
    assertArrayEquals(input, MoveToFrontCodec.decode(encoded));

    final byte[] repeated = "aaaa".getBytes(StandardCharsets.UTF_8);
    final byte[] repeatedEncoded = MoveToFrontCodec.encode(repeated);
    assertEquals((byte) 'a', repeatedEncoded[0]);
    assertEquals((byte) 0, repeatedEncoded[1]);
    assertEquals((byte) 0, repeatedEncoded[2]);
    assertEquals((byte) 0, repeatedEncoded[3]);
    assertArrayEquals(repeated, MoveToFrontCodec.decode(repeatedEncoded));

    final byte[] allBytes = new byte[256 * 3];
    for (int index = 0; index < allBytes.length; index++) {
      allBytes[index] = (byte) (index % 256);
    }
    assertArrayEquals(allBytes, MoveToFrontCodec.decode(MoveToFrontCodec.encode(allBytes)));
  }
}

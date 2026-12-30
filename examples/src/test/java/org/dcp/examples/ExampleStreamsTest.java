/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.io.ByteArrayOutputStream;
import org.junit.Test;

public class ExampleStreamsTest {

  @Test
  public void testIntVarintsReuseBase128Encoding() {
    final int[] values = {Integer.MIN_VALUE, -1000, -1, 0, 1, 127, 128, 16384, Integer.MAX_VALUE};
    final byte[] encoded = ExampleStreams.toVarints(values);
    assertArrayEquals(values, ExampleStreams.fromVarints(encoded, values.length));
    final ByteArrayOutputStream stream = new ByteArrayOutputStream();
    for (final int value : values) {
      ExampleStreams.writeVarint(stream, value);
    }
    assertArrayEquals(encoded, stream.toByteArray());
    final int[] position = {0};
    for (final int value : values) {
      assertEquals(value, ExampleStreams.readVarint(encoded, position));
    }
    assertEquals(encoded.length, position[0]);
    expectIllegal(() -> ExampleStreams.toVarints(null));
    expectIllegal(() -> ExampleStreams.fromVarints(null, 1));
    expectIllegal(() -> ExampleStreams.fromVarints(new byte[0], -1));
    expectIllegal(() -> ExampleStreams.fromVarints(new byte[] {(byte) 0x80}, 1));
    expectIllegal(() -> ExampleStreams.writeVarint(null, 1));
    expectIllegal(() -> ExampleStreams.readVarint(null, new int[] {0}));
    expectIllegal(() -> ExampleStreams.readVarint(new byte[] {1}, new int[] {1}));
    expectIllegal(() -> ExampleStreams.readVarint(new byte[0], new int[0]));
    expectIllegal(
        () ->
            ExampleStreams.fromVarints(
                new byte[] {(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, 0},
                1));
  }
}

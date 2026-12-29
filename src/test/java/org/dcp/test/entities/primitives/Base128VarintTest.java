/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.primitives;

import static org.junit.Assert.assertEquals;

import org.dcp.entities.primitives.Base128Varint;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class Base128VarintTest {

  @Test
  public void testUnsignedAndSignedRoundTrip() {
    final long[] unsignedValues = {0L, 1L, 127L, 128L, 300L, 16384L, 0xFFFFFFFFL, Long.MAX_VALUE};
    for (final long value : unsignedValues) {
      final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
      Base128Varint.writeUnsigned(output, value);
      output.flushBits();
      assertEquals(
          value, Base128Varint.readUnsigned(new ByteArrayBitInputStream(output.toByteArray())));
    }
    final ByteArrayBitOutputStream known = new ByteArrayBitOutputStream();
    Base128Varint.writeUnsigned(known, 300L);
    known.flushBits();
    assertEquals(2, known.toByteArray().length);
    assertEquals((byte) 0xAC, known.toByteArray()[0]);
    assertEquals((byte) 0x02, known.toByteArray()[1]);

    final long[] signedValues = {0L, -1L, 1L, -2L, 2L, Long.MIN_VALUE, Long.MAX_VALUE, -1234567L};
    for (final long value : signedValues) {
      final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
      Base128Varint.writeSigned(output, value);
      output.flushBits();
      assertEquals(
          value, Base128Varint.readSigned(new ByteArrayBitInputStream(output.toByteArray())));
    }
    final Base128Varint object = Base128Varint.ofSigned(-42L);
    final ByteArrayBitOutputStream objectOutput = new ByteArrayBitOutputStream();
    object.writeTo(objectOutput);
    objectOutput.flushBits();
    assertEquals(
        -42L,
        Base128Varint.ofSigned(0L)
            .readFrom(new ByteArrayBitInputStream(objectOutput.toByteArray()))
            .value());
  }
}

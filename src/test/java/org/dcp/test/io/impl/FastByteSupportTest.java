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
package org.dcp.test.io.impl;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.BitStreamMetrics;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.junit.Test;

public class FastByteSupportTest {

  @Test
  public void testByteArrayStreamsAlignedAndUnaligned() {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeByte(0xAB);
    output.writeBytes(new byte[] {1, 2, 3}, 0, 3);
    output.writeBit(Bit.TRUE);
    output.writeBit(Bit.FALSE);
    output.writeByte(0x5A);
    final byte[] encoded = output.toByteArray();
    assertEquals(6, encoded.length);
    assertEquals((byte) 0xAB, encoded[0]);
    assertEquals((byte) 0x96, encoded[4]);

    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    assertEquals((byte) 0xAB, input.readByte());
    final byte[] middle = new byte[3];
    input.readBytes(middle, 0, 3);
    assertArrayEquals(new byte[] {1, 2, 3}, middle);
    assertTrue(input.readBit().value());
    assertEquals(false, input.readBit().value());
    assertEquals((byte) 0x5A, input.readByte());
    assertEquals(0, input.available());

    final BitStreamMetrics outputMetrics = output.metrics();
    assertEquals(4, outputMetrics.bytesWritten());
    assertEquals(42, outputMetrics.bitsWritten());
    final BitStreamMetrics inputMetrics = input.metrics();
    assertEquals(4, inputMetrics.bytesRead());
    assertEquals(42, inputMetrics.bitsRead());
  }

  @Test
  public void testUnalignedUnalignedByteRoundTrip() {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBit(Bit.TRUE);
    output.writeByte(0x12);
    output.writeBits(() -> new org.dcp.entities.bit.BitBuffer("101").iterator());
    final byte[] encoded = output.toByteArray();
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    assertTrue(input.readBit().value());
    assertEquals((byte) 0x12, input.readByte());
    assertTrue(input.readBit().value());
    assertEquals(false, input.readBit().value());
    assertTrue(input.readBit().value());
  }

  @Test
  public void testChannelStreamsUseBuffersAndMetrics() {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream channelOutput = new ChannelBitOutputStream(Channels.newChannel(output));
    final byte[] payload = new byte[10000];
    for (int index = 0; index < payload.length; index++) payload[index] = (byte) index;
    channelOutput.writeBytes(payload, 0, payload.length);
    channelOutput.writeByte(0x7F);
    channelOutput.flushBits();
    assertEquals(payload.length + 1, output.size());
    assertEquals((long) payload.length + 1, channelOutput.metrics().bytesWritten());
    assertEquals((long) (payload.length + 1) * 8L, channelOutput.metrics().bitsWritten());
    assertEquals(1, channelOutput.metrics().flushes());

    final BitInputStream channelInput =
        new ChannelBitInputStream(
            Channels.newChannel(new ByteArrayInputStream(output.toByteArray())));
    final byte[] readBack = new byte[payload.length];
    channelInput.readBytes(readBack, 0, readBack.length);
    assertArrayEquals(payload, readBack);
    assertEquals((byte) 0x7F, channelInput.readByte());
    assertEquals(10001, channelInput.metrics().bytesRead());
    assertEquals(80008, channelInput.metrics().bitsRead());
  }

  @Test
  public void testMixedBitAndByteChannelAccess() {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream channelOutput = new ChannelBitOutputStream(Channels.newChannel(output));
    channelOutput.writeBit(Bit.FALSE);
    channelOutput.writeBits(() -> new org.dcp.entities.bit.BitBuffer("1010101").iterator());
    channelOutput.writeByte(0x33);
    channelOutput.flushBits();

    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(output.toByteArray());
    assertEquals(false, input.readBit().value());
    assertEquals((byte) 0b10101010, input.readByte());
    final boolean[] remaining = {false, true, true, false, false, true, true};
    for (final boolean expected : remaining) {
      assertEquals(expected, input.readBit().value());
    }
  }
}

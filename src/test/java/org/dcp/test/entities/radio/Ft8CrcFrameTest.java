/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.radio;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.radio.Ft8CrcFrame;
import org.junit.Test;

public class Ft8CrcFrameTest {

  @Test
  public void testPublishedCqPayloadCrc() {
    final boolean[] payload = publishedCqPayload();
    assertEquals(0xB2E, Ft8CrcFrame.computeCrc(payload));
    final boolean[] message = Ft8CrcFrame.appendCrc(payload);
    int crc = 0;
    for (int bit = Ft8CrcFrame.PAYLOAD_BITS; bit < Ft8CrcFrame.MESSAGE_BITS; bit++) {
      crc = (crc << 1) | (message[bit] ? 1 : 0);
    }
    assertEquals(0xB2E, crc);
    assertTrue(Ft8CrcFrame.verify(message));
  }

  @Test
  public void testFt8CrcFrame() {
    final boolean[] payload = new boolean[Ft8CrcFrame.PAYLOAD_BITS];
    for (int bit = 0; bit < payload.length; bit++) payload[bit] = (bit * 37) % 5 == 0;
    final int crc = Ft8CrcFrame.computeCrc(payload);
    assertTrue(crc >= 0 && crc < (1 << Ft8CrcFrame.CRC_BITS));
    final boolean[] message = Ft8CrcFrame.appendCrc(payload);
    assertEquals(Ft8CrcFrame.MESSAGE_BITS, message.length);
    for (int bit = 0; bit < Ft8CrcFrame.PAYLOAD_BITS; bit++) {
      assertEquals(payload[bit], message[bit]);
    }
    assertTrue(Ft8CrcFrame.verify(message));
    message[3] = !message[3];
    assertFalse(Ft8CrcFrame.verify(message));
    expectIllegal(() -> Ft8CrcFrame.computeCrc(null));
    expectIllegal(() -> Ft8CrcFrame.computeCrc(new boolean[76]));
    expectIllegal(() -> Ft8CrcFrame.appendCrc(new boolean[76]));
    expectIllegal(() -> Ft8CrcFrame.verify(null));
    expectIllegal(() -> Ft8CrcFrame.verify(new boolean[90]));
  }

  private static boolean[] publishedCqPayload() {
    final byte[] message = {
      0x00, 0x00, 0x00, 0x20, 0x4D, (byte) 0xEF, 0x1A, (byte) 0x8A, 0x19, (byte) 0x88
    };
    final boolean[] payload = new boolean[Ft8CrcFrame.PAYLOAD_BITS];
    for (int bit = 0; bit < payload.length; bit++) {
      payload[bit] = ((message[bit / 8] & 0xFF) >>> (7 - (bit % 8)) & 1) != 0;
    }
    return payload;
  }
}

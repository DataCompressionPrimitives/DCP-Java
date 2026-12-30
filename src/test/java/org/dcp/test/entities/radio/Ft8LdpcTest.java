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
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.radio.Ft8CrcFrame;
import org.dcp.entities.radio.Ft8Ldpc;
import org.junit.Test;

public class Ft8LdpcTest {

  @Test
  public void testFt8LdpcParityAndVerification() {
    final boolean[] message = new boolean[Ft8Ldpc.MESSAGE_BITS];
    for (int bit = 0; bit < message.length; bit++) {
      message[bit] = (bit * 37) % 5 == 0;
    }
    final boolean[] parity = Ft8Ldpc.parityBits(message);
    assertEquals(Ft8Ldpc.PARITY_BITS, parity.length);
    final byte[] packed = new byte[11];
    for (int bit = 0; bit < parity.length; bit++) {
      if (parity[bit]) packed[bit / 8] |= (byte) (0x80 >>> (bit % 8));
    }
    assertArrayEquals(
        new byte[] {
          0x0A,
          (byte) 0xD6,
          (byte) 0xC3,
          0x50,
          (byte) 0x87,
          0x6A,
          (byte) 0xB6,
          (byte) 0xCF,
          0x10,
          0x75,
          (byte) 0xE0
        },
        packed);
    final boolean[] codeword = Ft8Ldpc.encode(message);
    assertEquals(Ft8Ldpc.CODEWORD_BITS, codeword.length);
    for (int bit = 0; bit < Ft8Ldpc.MESSAGE_BITS; bit++) {
      assertEquals(message[bit], codeword[bit]);
    }
    for (int bit = 0; bit < Ft8Ldpc.PARITY_BITS; bit++) {
      assertEquals(parity[bit], codeword[Ft8Ldpc.MESSAGE_BITS + bit]);
    }
    assertTrue(Ft8Ldpc.verify(codeword));
    codeword[173] = !codeword[173];
    assertFalse(Ft8Ldpc.verify(codeword));
    final boolean[] allZero = new boolean[Ft8Ldpc.MESSAGE_BITS];
    final boolean[] zeroCodeword = Ft8Ldpc.encode(allZero);
    assertTrue(Ft8Ldpc.verify(zeroCodeword));
    for (final boolean bit : Ft8Ldpc.parityBits(allZero)) assertFalse(bit);
    expectIllegal(() -> Ft8Ldpc.parityBits(null));
    expectIllegal(() -> Ft8Ldpc.parityBits(new boolean[90]));
    expectIllegal(() -> Ft8Ldpc.encode(new boolean[92]));
    expectIllegal(() -> Ft8Ldpc.verify(null));
    expectIllegal(() -> Ft8Ldpc.verify(new boolean[173]));
  }

  @Test
  public void testPublishedCqPayloadParity() {
    final byte[] published = {
      0x00, 0x00, 0x00, 0x20, 0x4D, (byte) 0xEF, 0x1A, (byte) 0x8A, 0x19, (byte) 0x88
    };
    final boolean[] payload = new boolean[Ft8CrcFrame.PAYLOAD_BITS];
    for (int bit = 0; bit < payload.length; bit++) {
      payload[bit] = ((published[bit / 8] & 0xFF) >>> (7 - (bit % 8)) & 1) != 0;
    }
    final boolean[] codeword = Ft8Ldpc.encode(Ft8CrcFrame.appendCrc(payload));
    assertTrue(Ft8Ldpc.verify(codeword));
    final byte[] parity = new byte[11];
    for (int bit = 0; bit < Ft8Ldpc.PARITY_BITS; bit++) {
      if (codeword[Ft8Ldpc.MESSAGE_BITS + bit]) {
        parity[bit / 8] |= (byte) (0x80 >>> (bit % 8));
      }
    }
    assertArrayEquals(
        new byte[] {
          (byte) 0xA8,
          0x24,
          0x6F,
          0x0F,
          0x03,
          (byte) 0xA5,
          (byte) 0xBE,
          (byte) 0x9A,
          0x42,
          (byte) 0x94,
          (byte) 0xC0
        },
        parity);
  }

  @Test
  public void testFt8CrcAndLdpcChain() {
    final boolean[] payload = new boolean[Ft8CrcFrame.PAYLOAD_BITS];
    for (int bit = 0; bit < payload.length; bit++) payload[bit] = (bit * 13) % 7 == 0;
    final boolean[] message = Ft8CrcFrame.appendCrc(payload);
    final boolean[] codeword = Ft8Ldpc.encode(message);
    assertTrue(Ft8Ldpc.verify(codeword));
    assertTrue(Ft8CrcFrame.verify(message));
    assertTrue(Ft8Ldpc.verify(Ft8Ldpc.encode(Ft8CrcFrame.appendCrc(payload))));
  }
}

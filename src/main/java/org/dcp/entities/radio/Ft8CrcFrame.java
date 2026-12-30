/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.radio;

import org.dcp.entities.Constants;
import org.dcp.entities.integrity.Crc;

/**
 * FT8/FT4 77-bit source payload + 14-bit CRC framing (CRC polynomial 0x6757).
 *
 * <p>The CRC is computed over the 77 payload bits padded with five zero bits (82 bits total), then
 * appended MSB-first to form the 91-bit message. LDPC parity generation is kept separate.
 */
public final class Ft8CrcFrame {

  public static final int PAYLOAD_BITS = 77;
  public static final int CRC_BITS = 14;
  public static final int MESSAGE_BITS = PAYLOAD_BITS + CRC_BITS;
  private static final int CRC_ZERO_PADDING_BITS = 5;
  private static final int CRC_ZERO_PADDED_BITS = PAYLOAD_BITS + CRC_ZERO_PADDING_BITS;
  private static final int MOST_SIGNIFICANT_BIT = 0x80;

  private Ft8CrcFrame() {}

  public static int computeCrc(final boolean[] payloadBits) {
    if (payloadBits == null || payloadBits.length != PAYLOAD_BITS) {
      throw new IllegalArgumentException("FT8 payload must contain 77 bits.");
    }
    final byte[] padded =
        new byte[(CRC_ZERO_PADDED_BITS + Constants.BITS_IN_A_BYTE - 1) / Constants.BITS_IN_A_BYTE];
    for (int bit = 0; bit < PAYLOAD_BITS; bit++) {
      if (payloadBits[bit])
        padded[bit / Constants.BITS_IN_A_BYTE] |=
            (byte) (MOST_SIGNIFICANT_BIT >>> (bit % Constants.BITS_IN_A_BYTE));
    }
    return (int) Crc.ft8().computeBits(padded, CRC_ZERO_PADDED_BITS);
  }

  public static boolean[] appendCrc(final boolean[] payloadBits) {
    final int crc = computeCrc(payloadBits);
    final boolean[] message = new boolean[MESSAGE_BITS];
    System.arraycopy(payloadBits, 0, message, 0, PAYLOAD_BITS);
    for (int bit = 0; bit < CRC_BITS; bit++) {
      message[PAYLOAD_BITS + bit] = ((crc >>> (CRC_BITS - 1 - bit)) & 1) != 0;
    }
    return message;
  }

  public static boolean verify(final boolean[] messageBits) {
    if (messageBits == null || messageBits.length != MESSAGE_BITS) {
      throw new IllegalArgumentException("FT8 message must contain 91 bits.");
    }
    final boolean[] payload = new boolean[PAYLOAD_BITS];
    System.arraycopy(messageBits, 0, payload, 0, PAYLOAD_BITS);
    final int crc = computeCrc(payload);
    for (int bit = 0; bit < CRC_BITS; bit++) {
      if (messageBits[PAYLOAD_BITS + bit] != (((crc >>> (CRC_BITS - 1 - bit)) & 1) != 0)) {
        return false;
      }
    }
    return true;
  }
}

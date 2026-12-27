/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.bit;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Adapter exposing block byte-array codecs through the streaming {@link BitStreamCodec} API. */
public final class ByteArrayCodecAdapter {

  private ByteArrayCodecAdapter() {}

  public interface BlockEncoder {
    byte[] encode(byte[] input);
  }

  public interface BlockDecoder {
    byte[] decode(byte[] encoded);
  }

  public static void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint,
      final BlockEncoder encoder) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Length hint must be non-negative.");
    }
    final byte[] input = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    final byte[] encoded = encoder.encode(input);
    new UnsignedInteger(encoded.length, 32).writeTo(bitOutputStream);
    BitStreamCodecSupport.writeBytes(bitOutputStream, encoded);
  }

  public static void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint,
      final BlockDecoder decoder) {
    final long encodedLength = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (encodedLength < 0 || encodedLength > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded block length out of range: %d", encodedLength));
    }
    final byte[] encoded = BitStreamCodecSupport.readBytes(bitInputStream, (int) encodedLength);
    final byte[] decoded = decoder.decode(encoded);
    if (hint != null && hint >= 0 && hint != decoded.length) {
      throw new IllegalArgumentException(
          String.format(
              "Decoded length does not match hint. Hint: %d Actual: %d", hint, decoded.length));
    }
    BitStreamCodecSupport.writeBytes(bitOutputStream, decoded);
  }
}

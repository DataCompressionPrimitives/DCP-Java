/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.primitives.EliasGammaInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Prefix-free variable-length codec for byte strings using varicode-style concatenated prefix
 * codes.
 *
 * <p>Streaming hint: the number of input bytes for {@link #encodeTo} and the number of decoded
 * output bytes for {@link #decodeFrom}.
 */
public final class VaricodeCodec implements BitStreamCodec<Integer> {

  public VaricodeCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Varicode length hint must be non-negative.");
    }
    for (int index = 0; index < hint; index++) {
      final long value = new UnsignedInteger(8).readFrom(bitInputStream).value();
      new EliasGammaInteger(value).writeTo(bitOutputStream);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Varicode length hint must be non-negative.");
    }
    for (int index = 0; index < hint; index++) {
      final long value = new EliasGammaInteger().readFrom(bitInputStream).value();
      if (value < 0 || value > 255) {
        throw new IllegalArgumentException(
            String.format("Varicode symbol out of range: %d", value));
      }
      new UnsignedInteger(value, 8).writeTo(bitOutputStream);
    }
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    for (final byte inputByte : input) {
      new EliasGammaInteger(inputByte & 0xFF).writeTo(bitOutputStream);
    }
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    final long length = BitUtil.readUnsignedLong(bitInputStream, 32);
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    final byte[] output = new byte[(int) length];
    for (int index = 0; index < output.length; index++) {
      final long value = new EliasGammaInteger().readFrom(bitInputStream).value();
      if (value < 0 || value > 255) {
        throw new IllegalArgumentException(
            String.format("Varicode symbol out of range: %d", value));
      }
      output[index] = (byte) value;
    }
    return output;
  }
}

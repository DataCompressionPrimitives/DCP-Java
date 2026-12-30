/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.integrity.Sha256;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Shared header, dictionary-prefix and verification logic for RFC 9842 codecs. */
final class DictionaryCodecSupport {

  private DictionaryCodecSupport() {}

  static void encode(
      final BitOutputStream output,
      final BitInputStream input,
      final SharedDictionaryHint hint,
      final BitStreamCodec<Long> delegate,
      final byte[] magic) {
    if (output == null || input == null) {
      throw new IllegalArgumentException("Output and input streams must not be null.");
    }
    validateHint(hint);
    final long totalLength = hint.totalLength();
    output.writeBytes(magic, 0, magic.length);
    output.writeBytes(hint.digestInternal(), 0, hint.digestInternal().length);
    delegate.encodeTo(
        output, new PrefixedBitInputStream(hint.dictionaryInternal(), input), totalLength);
  }

  static void decode(
      final BitInputStream input,
      final BitOutputStream output,
      final SharedDictionaryHint hint,
      final BitStreamCodec<Long> delegate,
      final byte[] magic) {
    if (input == null || output == null) {
      throw new IllegalArgumentException("Input and output streams must not be null.");
    }
    validateHint(hint);
    final byte[] actualMagic = new byte[magic.length];
    input.readBytes(actualMagic, 0, actualMagic.length);
    for (int index = 0; index < magic.length; index++) {
      if (actualMagic[index] != magic[index]) {
        throw new IllegalArgumentException("Invalid shared-dictionary stream magic.");
      }
    }
    final byte[] digest = new byte[Sha256.DIGEST_BYTES];
    input.readBytes(digest, 0, digest.length);
    if (!Sha256.matches(hint.digestInternal(), digest)) {
      throw new IllegalArgumentException("Shared-dictionary SHA-256 digest mismatch.");
    }
    final long totalLength = hint.totalLength();
    final byte[] decoded;
    try (ByteArrayBitOutputStream decodedOutput = new ByteArrayBitOutputStream()) {
      delegate.decodeFrom(input, decodedOutput, totalLength);
      decoded = decodedOutput.toByteArray();
    }
    final byte[] dictionary = hint.dictionaryInternal();
    if (decoded.length < dictionary.length) {
      throw new IllegalArgumentException("Shared-dictionary decoded prefix is truncated.");
    }
    for (int index = 0; index < dictionary.length; index++) {
      if (decoded[index] != dictionary[index]) {
        throw new IllegalArgumentException("Shared-dictionary decoded prefix does not match.");
      }
    }
    final int contentLength = decoded.length - dictionary.length;
    if (contentLength != hint.contentLength()) {
      throw new IllegalArgumentException(
          String.format(
              "Shared-dictionary content length mismatch. Expected: %d Actual: %d",
              hint.contentLength(), contentLength));
    }
    output.writeBytes(decoded, dictionary.length, contentLength);
  }

  private static void validateHint(final SharedDictionaryHint hint) {
    if (hint == null) {
      throw new IllegalArgumentException("Shared-dictionary hint must not be null.");
    }
  }

  private static final class PrefixedBitInputStream implements BitInputStream {
    private final byte[] prefix;
    private int prefixByte = 0;
    private int prefixBit = 0;
    private final BitInputStream remainder;

    PrefixedBitInputStream(final byte[] prefix, final BitInputStream remainder) {
      this.prefix = prefix;
      this.remainder = remainder;
    }

    @Override
    public Bit readBit() {
      if (prefixByte < prefix.length) {
        final int bit = (prefix[prefixByte] >>> (7 - prefixBit)) & 1;
        prefixBit++;
        if (prefixBit == 8) {
          prefixBit = 0;
          prefixByte++;
        }
        return Bit.valueOf(bit != 0);
      }
      return remainder.readBit();
    }

    @Override
    public byte readByte() {
      if (prefixBit == 0 && prefixByte < prefix.length) {
        return prefix[prefixByte++];
      }
      if (prefixByte < prefix.length) {
        int value = 0;
        for (int index = 0; index < 8; index++) {
          value = (value << 1) | (int) readBit().intValue();
        }
        return (byte) value;
      }
      return remainder.readByte();
    }

    @Override
    public void readBytes(final byte[] destination, final int offset, final int length) {
      int remaining = length;
      int destinationOffset = offset;
      if (prefixBit == 0 && prefixByte < prefix.length) {
        final int prefixCopy = Math.min(prefix.length - prefixByte, remaining);
        System.arraycopy(prefix, prefixByte, destination, destinationOffset, prefixCopy);
        prefixByte += prefixCopy;
        destinationOffset += prefixCopy;
        remaining -= prefixCopy;
      }
      while (remaining > 0 && prefixByte < prefix.length) {
        destination[destinationOffset++] = readByte();
        remaining--;
      }
      if (remaining > 0) {
        remainder.readBytes(destination, destinationOffset, remaining);
      }
    }
  }
}

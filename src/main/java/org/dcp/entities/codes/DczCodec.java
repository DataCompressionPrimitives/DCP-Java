/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * RFC 9842 {@code dcz} Dictionary-Compressed Zstandard framing codec.
 *
 * <p>Writes the 40-byte fixed header (Zstandard skippable-frame magic {@code 5E 2A 4D 18 20 00 00
 * 00} plus the 32-byte dictionary SHA-256) followed by a Zstandard stream over the dictionary
 * prefix and input content. Decoding verifies the digest and dictionary prefix before emitting
 * content.
 *
 * <p><strong>Memory contract:</strong> delegates buffering to {@link ZstandardCodec}; decoding
 * buffers the decoded dictionary-prefixed payload to validate and strip the prefix.
 */
public final class DczCodec implements BufferingBitStreamCodec<SharedDictionaryHint> {

  private static final byte[] MAGIC = {(byte) 0x5E, 0x2A, 0x4D, 0x18, 0x20, 0x00, 0x00, 0x00};

  public DczCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream output, final BitInputStream input, final SharedDictionaryHint hint) {
    DictionaryCodecSupport.encode(output, input, hint, new ZstandardCodec(), MAGIC);
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final SharedDictionaryHint hint) {
    DictionaryCodecSupport.decode(input, output, hint, new ZstandardCodec(), MAGIC);
  }
}

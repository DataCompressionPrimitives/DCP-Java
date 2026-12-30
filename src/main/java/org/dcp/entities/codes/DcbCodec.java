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
 * RFC 9842 {@code dcb} Dictionary-Compressed Brotli framing codec.
 *
 * <p>Writes the 36-byte fixed header (magic {@code FF 44 43 42} plus the 32-byte dictionary
 * SHA-256) followed by a Brotli stream over the dictionary prefix and input content. Decoding
 * verifies the digest and dictionary prefix before emitting content.
 *
 * <p><strong>Memory contract:</strong> delegates buffering to {@link BrotliCodec}; decoding buffers
 * the decoded dictionary-prefixed payload to validate and strip the prefix.
 */
public final class DcbCodec implements BufferingBitStreamCodec<SharedDictionaryHint> {

  private static final byte[] MAGIC = {(byte) 0xFF, 0x44, 0x43, 0x42};

  public DcbCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream output, final BitInputStream input, final SharedDictionaryHint hint) {
    DictionaryCodecSupport.encode(output, input, hint, new BrotliCodec(), MAGIC);
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final SharedDictionaryHint hint) {
    DictionaryCodecSupport.decode(input, output, hint, new BrotliCodec(), MAGIC);
  }
}

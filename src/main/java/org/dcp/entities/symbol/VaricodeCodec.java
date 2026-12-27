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
package org.dcp.entities.symbol;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.EliasGammaInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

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
    return BitStreamCodecSupport.encodeWithLengthHeader(new VaricodeCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new VaricodeCodec(), encoded);
  }
}

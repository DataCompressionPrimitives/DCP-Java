/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayOutputStream;

/**
 * Run-length encoding codec for byte arrays.
 *
 * <p>The encoded form is a sequence of triples: one byte symbol followed by a big-endian 16-bit run
 * length (1..65535). Runs longer than 65535 are split into multiple triples.
 */
public final class RunLengthCodec {

  private static final int MAXIMUM_RUN_LENGTH = 65535;

  private RunLengthCodec() {}

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    int index = 0;
    while (index < input.length) {
      final byte symbol = input[index];
      int runLength = 1;
      while (index + runLength < input.length
          && input[index + runLength] == symbol
          && runLength < MAXIMUM_RUN_LENGTH) {
        runLength++;
      }
      output.write(symbol);
      output.write((runLength >>> 8) & 0xFF);
      output.write(runLength & 0xFF);
      index += runLength;
    }
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if ((encoded.length % 3) != 0) {
      throw new IllegalArgumentException(
          String.format("Encoded RLE length must be a multiple of 3. Length: %d", encoded.length));
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    for (int index = 0; index < encoded.length; index += 3) {
      final byte symbol = encoded[index];
      final int runLength = ((encoded[index + 1] & 0xFF) << 8) | (encoded[index + 2] & 0xFF);
      if (runLength == 0) {
        throw new IllegalArgumentException("Run length zero is invalid.");
      }
      for (int count = 0; count < runLength; count++) {
        output.write(symbol);
      }
    }
    return output.toByteArray();
  }
}

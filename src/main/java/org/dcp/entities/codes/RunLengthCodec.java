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
package org.dcp.entities.codes;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Run-length encoding codec for byte arrays.
 *
 * <p>The encoded form is a sequence of triples: one byte symbol followed by a big-endian 16-bit run
 * length (1..65535). Runs longer than 65535 are split into multiple triples.
 *
 * <p>Streaming hint: the number of input bytes for {@link #encodeTo} and the number of decoded
 * output bytes for {@link #decodeFrom}.
 */
public final class RunLengthCodec implements BitStreamCodec<Integer> {

  private static final int MAXIMUM_RUN_LENGTH = 65535;

  public RunLengthCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Run-length length hint must be non-negative.");
    }
    int remaining = hint;
    if (remaining == 0) return;
    int currentSymbol = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
    int runLength = 1;
    remaining--;
    while (remaining > 0) {
      final int nextSymbol = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
      remaining--;
      if (nextSymbol == currentSymbol && runLength < MAXIMUM_RUN_LENGTH) {
        runLength++;
      } else {
        emitRun(bitOutputStream, currentSymbol, runLength);
        currentSymbol = nextSymbol;
        runLength = 1;
      }
    }
    emitRun(bitOutputStream, currentSymbol, runLength);
  }

  private static void emitRun(
      final BitOutputStream bitOutputStream, final int symbol, final int runLength) {
    new UnsignedInteger(symbol, 8).writeTo(bitOutputStream);
    new UnsignedInteger(runLength, 16).writeTo(bitOutputStream);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Run-length length hint must be non-negative.");
    }
    int produced = 0;
    while (produced < hint) {
      final int symbol = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
      final int runLength = (int) new UnsignedInteger(16).readFrom(bitInputStream).value();
      if (runLength < 1) {
        throw new IllegalArgumentException("Run length zero is invalid.");
      }
      if (produced + runLength > hint) {
        throw new IllegalArgumentException("Run length exceeds hinted output size.");
      }
      final UnsignedInteger byteValue = new UnsignedInteger(symbol, 8);
      for (int count = 0; count < runLength; count++) {
        byteValue.writeTo(bitOutputStream);
      }
      produced += runLength;
    }
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    int index = 0;
    while (index < input.length) {
      final byte symbol = input[index];
      int runLength = 1;
      while (index + runLength < input.length
          && input[index + runLength] == symbol
          && runLength < MAXIMUM_RUN_LENGTH) {
        runLength++;
      }
      output.writeByte(symbol & 0xFF);
      new UnsignedInteger(runLength, 16).writeTo(output);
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
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    for (int index = 0; index < encoded.length; index += 3) {
      final byte symbol = encoded[index];
      final int runLength = ((encoded[index + 1] & 0xFF) << 8) | (encoded[index + 2] & 0xFF);
      if (runLength == 0) {
        throw new IllegalArgumentException("Run length zero is invalid.");
      }
      for (int count = 0; count < runLength; count++) {
        output.writeByte(symbol & 0xFF);
      }
    }
    return output.toByteArray();
  }
}

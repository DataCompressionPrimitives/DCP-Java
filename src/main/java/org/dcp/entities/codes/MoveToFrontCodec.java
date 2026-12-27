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

/**
 * Move-to-front transform and inverse for byte arrays.
 *
 * <p>Maintains a list of all 256 byte values in their current order. Each symbol is replaced by its
 * current index in the list and then moved to the front.
 *
 * <p>Streaming hint: the number of input bytes for {@link #encodeTo} and the number of decoded
 * output bytes for {@link #decodeFrom}.
 */
public final class MoveToFrontCodec implements BitStreamCodec<Integer> {

  public MoveToFrontCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("MTF length hint must be non-negative.");
    }
    final int[] list = initialList();
    for (int index = 0; index < hint; index++) {
      final int symbol = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
      final int position = findPosition(list, symbol);
      new UnsignedInteger(position, 8).writeTo(bitOutputStream);
      moveToFront(list, position);
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("MTF length hint must be non-negative.");
    }
    final int[] list = initialList();
    for (int index = 0; index < hint; index++) {
      final int position = (int) new UnsignedInteger(8).readFrom(bitInputStream).value();
      final int symbol = list[position];
      new UnsignedInteger(symbol, 8).writeTo(bitOutputStream);
      moveToFront(list, position);
    }
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final int[] list = initialList();
    final byte[] output = new byte[input.length];
    for (int index = 0; index < input.length; index++) {
      final int symbol = input[index] & 0xFF;
      final int position = findPosition(list, symbol);
      output[index] = (byte) position;
      moveToFront(list, position);
    }
    return output;
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    final int[] list = initialList();
    final byte[] output = new byte[encoded.length];
    for (int index = 0; index < encoded.length; index++) {
      final int position = encoded[index] & 0xFF;
      final int symbol = list[position];
      output[index] = (byte) symbol;
      moveToFront(list, position);
    }
    return output;
  }

  private static int[] initialList() {
    final int[] list = new int[256];
    for (int index = 0; index < 256; index++) {
      list[index] = index;
    }
    return list;
  }

  private static int findPosition(final int[] list, final int symbol) {
    for (int index = 0; index < list.length; index++) {
      if (list[index] == symbol) return index;
    }
    throw new IllegalArgumentException(
        String.format("Symbol not found in table. Symbol: %d", symbol));
  }

  private static void moveToFront(final int[] list, final int position) {
    final int symbol = list[position];
    for (int index = position; index > 0; index--) {
      list[index] = list[index - 1];
    }
    list[0] = symbol;
  }
}

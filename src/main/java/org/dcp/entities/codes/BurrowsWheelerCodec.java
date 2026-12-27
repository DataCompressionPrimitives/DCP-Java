/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import static org.dcp.entities.Constants.BITS_IN_AN_INT;
import static org.dcp.entities.Constants.SYMBOL_COUNT;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Burrows-Wheeler Transform (regular cyclic rotations) and inverse, with binary serialization. */
public final class BurrowsWheelerCodec implements BitStreamCodec<Integer> {

  public BurrowsWheelerCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("BWT length hint must be non-negative.");
    }
    final byte[] input = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    final Result result = forward(input);
    new UnsignedInteger(result.primaryIndex, BITS_IN_AN_INT).writeTo(bitOutputStream);
    BitStreamCodecSupport.writeBytes(bitOutputStream, result.lastColumn);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("BWT length hint must be non-negative.");
    }
    final long primaryIndex = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
    final byte[] lastColumn = BitStreamCodecSupport.readBytes(bitInputStream, hint);
    final byte[] decoded = inverse(lastColumn, (int) primaryIndex);
    BitStreamCodecSupport.writeBytes(bitOutputStream, decoded);
  }

  public static final class Result {
    public final byte[] lastColumn;
    public final int primaryIndex;

    Result(final byte[] lastColumn, final int primaryIndex) {
      this.lastColumn = lastColumn;
      this.primaryIndex = primaryIndex;
    }
  }

  public static Result forward(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final int length = input.length;
    if (length == 0) {
      return new Result(new byte[0], 0);
    }
    final int[] order = sortedRotationStarts(input);
    final byte[] lastColumn = new byte[length];
    int primaryIndex = 0;
    for (int row = 0; row < length; row++) {
      final int start = order[row];
      lastColumn[row] = input[(start + length - 1) % length];
      if (start == 0) {
        primaryIndex = row;
      }
    }
    return new Result(lastColumn, primaryIndex);
  }

  public static byte[] inverse(final byte[] lastColumn, final int primaryIndex) {
    if (lastColumn == null) {
      throw new IllegalArgumentException("Last column must not be null.");
    }
    final int length = lastColumn.length;
    if (length == 0) {
      return new byte[0];
    }
    if (primaryIndex < 0 || primaryIndex >= length) {
      throw new IllegalArgumentException(
          String.format("Primary index out of range. Index: %d Length: %d", primaryIndex, length));
    }
    final int[] counts = new int[SYMBOL_COUNT];
    for (final byte symbol : lastColumn) {
      counts[symbol & 0xFF]++;
    }
    final int[] starts = new int[SYMBOL_COUNT];
    int cumulative = 0;
    for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
      starts[symbol] = cumulative;
      cumulative += counts[symbol];
    }
    final int[] nextRow = new int[length];
    final int[] occurrences = new int[SYMBOL_COUNT];
    for (int row = 0; row < length; row++) {
      final int symbol = lastColumn[row] & 0xFF;
      nextRow[row] = starts[symbol] + occurrences[symbol];
      occurrences[symbol]++;
    }
    final byte[] result = new byte[length];
    int row = primaryIndex;
    for (int position = length - 1; position >= 0; position--) {
      result[position] = lastColumn[row];
      row = nextRow[row];
    }
    return result;
  }

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayBitOutputStream byteArrayOutputStream = new ByteArrayBitOutputStream();
    final BitOutputStream bitOutputStream = byteArrayOutputStream;
    new UnsignedInteger(input.length, BITS_IN_AN_INT).writeTo(bitOutputStream);
    if (input.length > 0) {
      final Result result = forward(input);
      new UnsignedInteger(result.primaryIndex, BITS_IN_AN_INT).writeTo(bitOutputStream);
      BitStreamCodecSupport.writeBytes(bitOutputStream, result.lastColumn);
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
    final BitInputStream bitInputStream = new ByteArrayBitInputStream(encoded);
    final long length = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    if (length == 0) {
      return new byte[0];
    }
    if (encoded.length != 8 + length) {
      throw new IllegalArgumentException(
          String.format(
              "Encoded BWT size mismatch. Expected: %d Actual: %d", 8 + length, encoded.length));
    }
    final long primaryIndex = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
    final byte[] lastColumn = BitStreamCodecSupport.readBytes(bitInputStream, (int) length);
    return inverse(lastColumn, (int) primaryIndex);
  }

  private static int[] sortedRotationStarts(final byte[] input) {
    final int length = input.length;
    int[] order = new int[length];
    int[] classes = new int[length];
    final int[] counts = new int[Math.max(SYMBOL_COUNT, length)];
    for (final byte symbol : input) {
      counts[symbol & 0xFF]++;
    }
    for (int symbol = 1; symbol < SYMBOL_COUNT; symbol++) {
      counts[symbol] += counts[symbol - 1];
    }
    for (int index = length - 1; index >= 0; index--) {
      final int symbol = input[index] & 0xFF;
      order[--counts[symbol]] = index;
    }
    int classCount = 1;
    classes[order[0]] = 0;
    for (int index = 1; index < length; index++) {
      if ((input[order[index]] & 0xFF) != (input[order[index - 1]] & 0xFF)) {
        classCount++;
      }
      classes[order[index]] = classCount - 1;
    }
    for (int shift = 1; shift < length && classCount < length; shift <<= 1) {
      final int[] newOrder = new int[length];
      for (int index = 0; index < length; index++) {
        int shifted = order[index] - shift;
        if (shifted < 0) shifted += length;
        newOrder[index] = shifted;
      }
      final int[] classCounts = new int[classCount];
      for (int index = 0; index < length; index++) {
        classCounts[classes[newOrder[index]]]++;
      }
      for (int index = 1; index < classCount; index++) {
        classCounts[index] += classCounts[index - 1];
      }
      for (int index = length - 1; index >= 0; index--) {
        final int start = newOrder[index];
        final int clazz = classes[start];
        order[--classCounts[clazz]] = start;
      }
      final int[] newClasses = new int[length];
      int newClassCount = 1;
      newClasses[order[0]] = 0;
      for (int index = 1; index < length; index++) {
        final int current = order[index];
        final int previous = order[index - 1];
        final int currentPair1 = classes[current];
        final int currentPair2 = classes[(current + shift) % length];
        final int previousPair1 = classes[previous];
        final int previousPair2 = classes[(previous + shift) % length];
        if (currentPair1 != previousPair1 || currentPair2 != previousPair2) {
          newClassCount++;
        }
        newClasses[current] = newClassCount - 1;
      }
      classes = newClasses;
      classCount = newClassCount;
    }
    return order;
  }
}

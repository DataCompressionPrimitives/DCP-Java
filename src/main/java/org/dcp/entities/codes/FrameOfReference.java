/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.Constants;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Frame-of-Reference encoding with minimum-width bit packing, optionally in independent blocks. */
public final class FrameOfReference {

  private static final int MAXIMUM_LONG_RESIDUAL_BITS = Constants.BITS_IN_A_LONG - 1;

  private FrameOfReference() {}

  public static void writeInts(
      final BitOutputStream output, final int[] values, final int blockSize) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    BitStreamCodecSupport.writeUnsigned(output, Math.max(0, blockSize), Constants.BITS_IN_AN_INT);
    if (values.length == 0) return;
    final int actualBlockSize = blockSize <= 0 ? values.length : blockSize;
    final long[] residuals = new long[actualBlockSize];
    for (int start = 0; start < values.length; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, values.length - start);
      int reference = values[start];
      int maximum = reference;
      for (int index = 1; index < length; index++) {
        final int value = values[start + index];
        if (value < reference) reference = value;
        if (value > maximum) maximum = value;
      }
      final long maximumResidual = (long) maximum - (long) reference;
      final int width =
          maximumResidual == 0
              ? 0
              : Constants.BITS_IN_A_LONG - Long.numberOfLeadingZeros(maximumResidual);
      BitStreamCodecSupport.writeFixedWidth(
          output, Integer.toUnsignedLong(reference), Constants.BITS_IN_AN_INT);
      BitStreamCodecSupport.writeUnsigned(output, width, Constants.BITS_IN_A_BYTE);
      for (int index = 0; index < length; index++) {
        residuals[index] = (long) values[start + index] - (long) reference;
      }
      BitStreamCodecSupport.writeFixedWidth(output, residuals, 0, length, width);
    }
  }

  public static int[] readInts(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    final int blockSize = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0 || blockSize < 0) {
      throw new IllegalArgumentException("Invalid frame-of-reference header.");
    }
    final int[] values = new int[count];
    if (count == 0) return values;
    final int actualBlockSize = blockSize == 0 ? count : blockSize;
    final long[] residuals = new long[actualBlockSize];
    for (int start = 0; start < count; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, count - start);
      final int reference =
          (int) BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_AN_INT);
      final int width = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_A_BYTE);
      if (width > Constants.BITS_IN_AN_INT) {
        throw new IllegalArgumentException("Invalid FOR bit width: " + width);
      }
      BitStreamCodecSupport.readFixedWidth(input, residuals, 0, length, width);
      for (int index = 0; index < length; index++) {
        values[start + index] = (int) (reference + residuals[index]);
      }
    }
    return values;
  }

  public static void writeLongs(
      final BitOutputStream output, final long[] values, final int blockSize) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    BitStreamCodecSupport.writeUnsigned(output, values.length, Constants.BITS_IN_AN_INT);
    BitStreamCodecSupport.writeUnsigned(output, Math.max(0, blockSize), Constants.BITS_IN_AN_INT);
    if (values.length == 0) return;
    final int actualBlockSize = blockSize <= 0 ? values.length : blockSize;
    final long[] residuals = new long[actualBlockSize];
    for (int start = 0; start < values.length; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, values.length - start);
      long reference = values[start];
      long maximum = reference;
      for (int index = 1; index < length; index++) {
        final long value = values[start + index];
        if (value < reference) reference = value;
        if (value > maximum) maximum = value;
      }
      final long maximumResidual;
      try {
        maximumResidual = Math.subtractExact(maximum, reference);
      } catch (final ArithmeticException exception) {
        throw new IllegalArgumentException(
            "FOR residual exceeds " + MAXIMUM_LONG_RESIDUAL_BITS + " bits.", exception);
      }
      final int width =
          maximumResidual == 0
              ? 0
              : Constants.BITS_IN_A_LONG - Long.numberOfLeadingZeros(maximumResidual);
      if (width > MAXIMUM_LONG_RESIDUAL_BITS) {
        throw new IllegalArgumentException(
            "FOR residual exceeds " + MAXIMUM_LONG_RESIDUAL_BITS + " bits.");
      }
      BitStreamCodecSupport.writeFixedWidth(output, reference, Constants.BITS_IN_A_LONG);
      BitStreamCodecSupport.writeUnsigned(output, width, Constants.BITS_IN_A_BYTE);
      for (int index = 0; index < length; index++) {
        try {
          residuals[index] = Math.subtractExact(values[start + index], reference);
        } catch (final ArithmeticException exception) {
          throw new IllegalArgumentException(
              "FOR residual exceeds " + MAXIMUM_LONG_RESIDUAL_BITS + " bits.", exception);
        }
      }
      BitStreamCodecSupport.writeFixedWidth(output, residuals, 0, length, width);
    }
  }

  public static long[] readLongs(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    final int blockSize = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
    if (count < 0 || blockSize < 0) {
      throw new IllegalArgumentException("Invalid frame-of-reference header.");
    }
    final long[] values = new long[count];
    if (count == 0) return values;
    final int actualBlockSize = blockSize == 0 ? count : blockSize;
    final long[] residuals = new long[actualBlockSize];
    for (int start = 0; start < count; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, count - start);
      final long reference = BitStreamCodecSupport.readFixedWidth(input, Constants.BITS_IN_A_LONG);
      final int width = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_A_BYTE);
      if (width > MAXIMUM_LONG_RESIDUAL_BITS) {
        throw new IllegalArgumentException("Invalid FOR bit width: " + width);
      }
      BitStreamCodecSupport.readFixedWidth(input, residuals, 0, length, width);
      for (int index = 0; index < length; index++) {
        values[start + index] = reference + residuals[index];
      }
    }
    return values;
  }
}

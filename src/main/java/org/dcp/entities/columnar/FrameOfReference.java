/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.columnar;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/** Frame-of-Reference encoding with minimum-width bit packing, optionally in independent blocks. */
public final class FrameOfReference {

  private FrameOfReference() {}

  public static void writeInts(
      final BitOutputStream output, final int[] values, final int blockSize) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    new UnsignedInteger(values.length, 32).writeTo(output);
    new UnsignedInteger(Math.max(0, blockSize), 32).writeTo(output);
    if (values.length == 0) return;
    final int actualBlockSize = blockSize <= 0 ? values.length : blockSize;
    for (int start = 0; start < values.length; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, values.length - start);
      int reference = values[start];
      for (int index = 1; index < length; index++) {
        reference = Math.min(reference, values[start + index]);
      }
      long maximumResidual = 0L;
      for (int index = 0; index < length; index++) {
        final long residual = (long) values[start + index] - reference;
        maximumResidual = Math.max(maximumResidual, residual);
      }
      final int width =
          32 - Integer.numberOfLeadingZeros((int) Math.min(0xFFFFFFFFL, maximumResidual));
      BitUtil.writeUnsignedLong(output, reference & 0xFFFFFFFFL, 32);
      new UnsignedInteger(width, 8).writeTo(output);
      for (int index = 0; index < length; index++) {
        final long residual = (long) values[start + index] - reference;
        BitUtil.writeUnsignedLong(output, residual, width);
      }
    }
  }

  public static int[] readInts(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) new UnsignedInteger(32).readFrom(input).value();
    final int blockSize = (int) new UnsignedInteger(32).readFrom(input).value();
    if (count < 0 || blockSize < 0) {
      throw new IllegalArgumentException("Invalid frame-of-reference header.");
    }
    final int[] values = new int[count];
    if (count == 0) return values;
    final int actualBlockSize = blockSize == 0 ? count : blockSize;
    for (int start = 0; start < count; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, count - start);
      final int reference = (int) BitUtil.readUnsignedLong(input, 32);
      final int width = (int) new UnsignedInteger(8).readFrom(input).value();
      if (width > 32) throw new IllegalArgumentException("Invalid FOR bit width: " + width);
      for (int index = 0; index < length; index++) {
        final long residual = BitUtil.readUnsignedLong(input, width);
        values[start + index] = (int) (reference + residual);
      }
    }
    return values;
  }

  public static void writeLongs(
      final BitOutputStream output, final long[] values, final int blockSize) {
    if (output == null || values == null) {
      throw new IllegalArgumentException("Output and values must not be null.");
    }
    new UnsignedInteger(values.length, 32).writeTo(output);
    new UnsignedInteger(Math.max(0, blockSize), 32).writeTo(output);
    if (values.length == 0) return;
    final int actualBlockSize = blockSize <= 0 ? values.length : blockSize;
    for (int start = 0; start < values.length; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, values.length - start);
      long reference = values[start];
      for (int index = 1; index < length; index++) {
        reference = Math.min(reference, values[start + index]);
      }
      long maximumResidual = 0L;
      for (int index = 0; index < length; index++) {
        final long residual;
        try {
          residual = Math.subtractExact(values[start + index], reference);
        } catch (final ArithmeticException exception) {
          throw new IllegalArgumentException("FOR residual exceeds 63 bits.", exception);
        }
        maximumResidual = Math.max(maximumResidual, residual);
      }
      final int width = 64 - Long.numberOfLeadingZeros(maximumResidual);
      if (width > 63) throw new IllegalArgumentException("FOR residual exceeds 63 bits.");
      BitUtil.writeUnsignedLong(output, reference, 64);
      new UnsignedInteger(width, 8).writeTo(output);
      for (int index = 0; index < length; index++) {
        final long residual = Math.subtractExact(values[start + index], reference);
        BitUtil.writeUnsignedLong(output, residual, width);
      }
    }
  }

  public static long[] readLongs(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int count = (int) new UnsignedInteger(32).readFrom(input).value();
    final int blockSize = (int) new UnsignedInteger(32).readFrom(input).value();
    if (count < 0 || blockSize < 0) {
      throw new IllegalArgumentException("Invalid frame-of-reference header.");
    }
    final long[] values = new long[count];
    if (count == 0) return values;
    final int actualBlockSize = blockSize == 0 ? count : blockSize;
    for (int start = 0; start < count; start += actualBlockSize) {
      final int length = Math.min(actualBlockSize, count - start);
      final long reference = BitUtil.readUnsignedLong(input, 64);
      final int width = (int) new UnsignedInteger(8).readFrom(input).value();
      if (width > 63) throw new IllegalArgumentException("Invalid FOR bit width: " + width);
      for (int index = 0; index < length; index++) {
        final long residual = BitUtil.readUnsignedLong(input, width);
        values[start + index] = reference + residual;
      }
    }
    return values;
  }
}

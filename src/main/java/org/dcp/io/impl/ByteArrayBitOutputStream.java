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
package org.dcp.io.impl;

import java.util.Arrays;
import org.dcp.entities.bit.Bit;
import org.dcp.io.BitOutputStream;
import org.dcp.io.BitStreamMetrics;

/** In-memory bit output stream backed directly by a growable byte array. */
public class ByteArrayBitOutputStream implements BitOutputStream {

  private static final int FIRST_BIT = 128;
  private static final int LAST_BIT = 1;

  private byte[] buffer = new byte[256];
  private int size = 0;
  private int mask = FIRST_BIT;
  private byte current = 0;
  private final BitStreamMetrics metrics = new BitStreamMetrics();

  private void appendByte(final byte value) {
    if (size == buffer.length) {
      buffer = Arrays.copyOf(buffer, buffer.length * 2);
    }
    buffer[size++] = value;
  }

  @Override
  public void writeBit(final Bit bit) {
    metrics.recordBitWrite();
    if (bit.value()) {
      current |= mask;
    }
    if (mask != LAST_BIT) {
      mask >>>= 1;
    } else {
      appendByte(current);
      mask = FIRST_BIT;
      current = 0;
    }
  }

  @Override
  public void writeByte(final int value) {
    if (mask == FIRST_BIT) {
      appendByte((byte) value);
      metrics.recordByteWrite();
      return;
    }
    BitOutputStream.super.writeByte(value);
  }

  @Override
  public void writeBytes(final byte[] data, final int offset, final int length) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (offset < 0 || length < 0 || offset + length > data.length) {
      throw new IndexOutOfBoundsException("Invalid write range.");
    }
    if (mask != FIRST_BIT) {
      BitOutputStream.super.writeBytes(data, offset, length);
      return;
    }
    final int required = size + length;
    if (required > buffer.length) {
      int newLength = buffer.length;
      while (newLength < required) newLength *= 2;
      buffer = Arrays.copyOf(buffer, newLength);
    }
    System.arraycopy(data, offset, buffer, size, length);
    size += length;
    metrics.recordBytesWritten(length);
  }

  @Override
  public void flushBits() {
    if (mask != FIRST_BIT) {
      appendByte(current);
      mask = FIRST_BIT;
      current = 0;
    }
    metrics.recordFlush();
  }

  public int size() {
    return size;
  }

  public byte[] toByteArray() {
    if (mask != FIRST_BIT) {
      flushBits();
    }
    return Arrays.copyOf(buffer, size);
  }

  @Override
  public BitStreamMetrics metrics() {
    return metrics;
  }
}

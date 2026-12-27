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

import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitStreamMetrics;

/** In-memory bit input stream backed directly by a byte array. */
public class ByteArrayBitInputStream implements BitInputStream {

  private static final int FIRST_BIT = 128;
  private static final int LAST_BIT = 1;

  private final byte[] data;
  private final int end;
  private int position = 0;
  private int mask = FIRST_BIT;
  private byte current = 0;
  private final BitStreamMetrics metrics = new BitStreamMetrics();

  public ByteArrayBitInputStream(final byte[] data) {
    this(data, 0, data == null ? 0 : data.length);
  }

  public ByteArrayBitInputStream(final byte[] data, final int offset, final int length) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (offset < 0 || length < 0 || offset + length > data.length) {
      throw new IndexOutOfBoundsException("Invalid data range.");
    }
    this.data = data;
    this.position = offset;
    this.end = offset + length;
  }

  @Override
  public Bit readBit() {
    metrics.recordBitRead();
    if (mask == FIRST_BIT) {
      if (position >= end) {
        throw new IllegalStateException("No more bytes to read.");
      }
      current = data[position++];
    }
    final Bit result = Bit.valueOf((current & mask) != 0);
    if (mask != LAST_BIT) {
      mask >>>= 1;
    } else {
      mask = FIRST_BIT;
    }
    return result;
  }

  @Override
  public byte readByte() {
    if (mask == FIRST_BIT) {
      if (position >= end) {
        throw new IllegalStateException("No more bytes to read.");
      }
      final byte value = data[position++];
      metrics.recordByteRead();
      return value;
    }
    return BitInputStream.super.readByte();
  }

  @Override
  public void readBytes(final byte[] destination, final int offset, final int length) {
    if (destination == null) throw new IllegalArgumentException("Destination must not be null.");
    if (offset < 0 || length < 0 || offset + length > destination.length) {
      throw new IndexOutOfBoundsException("Invalid read range.");
    }
    if (mask != FIRST_BIT) {
      BitInputStream.super.readBytes(destination, offset, length);
      return;
    }
    if (position + length > end) {
      throw new IllegalStateException("No more bytes to read.");
    }
    System.arraycopy(data, position, destination, offset, length);
    position += length;
    metrics.recordBytesRead(length);
  }

  public int available() {
    return end - position;
  }

  @Override
  public BitStreamMetrics metrics() {
    return metrics;
  }
}

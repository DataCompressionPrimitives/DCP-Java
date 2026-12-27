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

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.ReadableByteChannel;
import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitStreamMetrics;

public class ChannelBitInputStream implements BitInputStream {

  private static final int FIRST_BIT = 128;
  private static final int LAST_BIT = 1;
  private static final int READ_BUFFER_SIZE = 8192;

  private final ReadableByteChannel byteChannel;
  private final ByteBuffer buffer;
  private final BitStreamMetrics metrics = new BitStreamMetrics();
  private int mask;
  private byte current;

  public ChannelBitInputStream(final ReadableByteChannel byteChannel) {
    this.byteChannel = byteChannel;
    this.buffer = ByteBuffer.allocate(READ_BUFFER_SIZE);
    this.buffer.limit(0);
    this.mask = FIRST_BIT;
  }

  private byte readChannelByte() {
    if (!buffer.hasRemaining()) {
      buffer.clear();
      final int count;
      try {
        count = byteChannel.read(buffer);
      } catch (IOException ioException) {
        throw new IllegalStateException(ioException);
      }
      if (count < 1) {
        throw new IllegalStateException("Unable to read from ReadableByteChannel.");
      }
      buffer.flip();
    }
    return buffer.get();
  }

  @Override
  public byte readByte() {
    if (mask == FIRST_BIT) {
      final byte value = readChannelByte();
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
    int remaining = length;
    int destinationOffset = offset;
    while (remaining > 0) {
      if (!buffer.hasRemaining()) {
        buffer.clear();
        final int count;
        try {
          count = byteChannel.read(buffer);
        } catch (IOException ioException) {
          throw new IllegalStateException(ioException);
        }
        if (count < 1) {
          throw new IllegalStateException("Unable to read from ReadableByteChannel.");
        }
        buffer.flip();
      }
      final int chunk = Math.min(remaining, buffer.remaining());
      buffer.get(destination, destinationOffset, chunk);
      metrics.recordBytesRead(chunk);
      destinationOffset += chunk;
      remaining -= chunk;
    }
  }

  @Override
  public Bit readBit() {
    metrics.recordBitRead();
    if (mask == FIRST_BIT) {
      current = readChannelByte();
    }
    final Bit readBit = Bit.valueOf((current & mask) != 0);
    if (mask != LAST_BIT) {
      mask >>>= 1;
    } else {
      mask = FIRST_BIT;
    }
    return readBit;
  }

  @Override
  public BitStreamMetrics metrics() {
    return metrics;
  }
}

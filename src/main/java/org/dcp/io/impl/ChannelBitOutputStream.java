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
import java.nio.channels.WritableByteChannel;
import org.dcp.entities.bit.Bit;
import org.dcp.io.BitOutputStream;
import org.dcp.io.BitStreamMetrics;

public class ChannelBitOutputStream implements BitOutputStream {

  private static final int FIRST_BIT = 128;
  private static final int LAST_BIT = 1;
  private static final int WRITE_BUFFER_SIZE = 8192;

  private final WritableByteChannel byteChannel;
  private final ByteBuffer buffer;
  private final BitStreamMetrics metrics = new BitStreamMetrics();
  private int mask;
  private byte current;

  public ChannelBitOutputStream(final WritableByteChannel byteChannel) {
    this.byteChannel = byteChannel;
    this.buffer = ByteBuffer.allocate(WRITE_BUFFER_SIZE);
    this.mask = FIRST_BIT;
  }

  private void flushBuffer() {
    buffer.flip();
    try {
      while (buffer.hasRemaining()) {
        byteChannel.write(buffer);
      }
    } catch (IOException ioException) {
      throw new IllegalStateException(ioException);
    }
    buffer.clear();
  }

  private void writeChannelByte(final byte byteWrite) {
    if (!buffer.hasRemaining()) {
      flushBuffer();
    }
    buffer.put(byteWrite);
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
      writeChannelByte(current);
      mask = FIRST_BIT;
      current = 0;
    }
  }

  @Override
  public void writeByte(final int value) {
    if (mask == FIRST_BIT) {
      writeChannelByte((byte) value);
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
    int remaining = length;
    int dataOffset = offset;
    while (remaining > 0) {
      if (!buffer.hasRemaining()) {
        flushBuffer();
      }
      final int chunk = Math.min(remaining, buffer.remaining());
      buffer.put(data, dataOffset, chunk);
      metrics.recordBytesWritten(chunk);
      dataOffset += chunk;
      remaining -= chunk;
    }
  }

  @Override
  public void flushBits() {
    if (mask != FIRST_BIT) {
      writeChannelByte(current);
      mask = FIRST_BIT;
      current = 0;
    }
    flushBuffer();
    metrics.recordFlush();
  }

  @Override
  public BitStreamMetrics metrics() {
    return metrics;
  }
}

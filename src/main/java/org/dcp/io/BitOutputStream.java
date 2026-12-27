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
package org.dcp.io;

import java.io.Closeable;
import org.dcp.entities.bit.Bit;

public interface BitOutputStream extends Closeable {
  public void writeBit(final Bit bit);

  public default void writeByte(final int value) {
    for (int bitIter = 7; bitIter >= 0; bitIter--) {
      writeBit(Bit.valueOf(((value >>> bitIter) & 1) != 0));
    }
  }

  public default void writeBytes(final byte[] data, final int offset, final int length) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (offset < 0 || length < 0 || offset + length > data.length) {
      throw new IndexOutOfBoundsException("Invalid write range.");
    }
    for (int index = 0; index < length; index++) {
      writeByte(data[offset + index] & 0xFF);
    }
  }

  public default void writeBytes(final byte[] data) {
    writeBytes(data, 0, data.length);
  }

  public default void writeBits(final Iterable<Bit> bits) {
    bits.forEach(bit -> writeBit(bit));
  }

  @Override
  default void close() {
    flushBits();
  }

  public void flushBits();

  public default BitStreamMetrics metrics() {
    return BitStreamMetrics.EMPTY;
  }
}

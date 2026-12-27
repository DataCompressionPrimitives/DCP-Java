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

import org.dcp.entities.bit.Bit;

public interface BitInputStream {
  public Bit readBit();

  public default byte readByte() {
    int value = 0;
    for (int bitIter = 0; bitIter < 8; bitIter++) {
      value = (value << 1) | (int) readBit().intValue();
    }
    return (byte) value;
  }

  public default void readBytes(final byte[] destination, final int offset, final int length) {
    if (destination == null) throw new IllegalArgumentException("Destination must not be null.");
    if (offset < 0 || length < 0 || offset + length > destination.length) {
      throw new IndexOutOfBoundsException("Invalid read range.");
    }
    for (int index = 0; index < length; index++) {
      destination[offset + index] = readByte();
    }
  }

  public default Iterable<Bit> readBits(final int toRead) {
    return () -> {
      return new java.util.Iterator<Bit>() {
        int readIter = 0;

        @Override
        public boolean hasNext() {
          return (readIter < toRead);
        }

        @Override
        public Bit next() {
          ++readIter;
          return readBit();
        }
      };
    };
  }

  public default void skipBits(final int toRead) {
    readBits(toRead).forEach(bit -> {});
  }

  public default BitStreamMetrics metrics() {
    return BitStreamMetrics.EMPTY;
  }
}

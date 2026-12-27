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
package org.dcp.util;

import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Bit level helpers for writing and reading fixed-width unsigned fields.
 *
 * <p>Widths up to 64 bits are supported. Values are treated as unsigned bit patterns; widths larger
 * than 64 bits write leading zero bits and reject non-zero high bits when reading.
 */
public final class BitUtil {

  private BitUtil() {}

  public static void writeUnsignedLong(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    if (bitOutputStream == null) throw new IllegalArgumentException("BitOutputStream is null.");
    if (sizeInBits < 0) {
      throw new IllegalArgumentException(
          String.format("Size cannot be negative. Size: %d", sizeInBits));
    }
    for (int bitIter = sizeInBits; bitIter > 64; bitIter--) {
      bitOutputStream.writeBit(Bit.FALSE);
    }
    final int bitsToWrite = Math.min(sizeInBits, 64);
    for (int bitIter = bitsToWrite - 1; bitIter >= 0; bitIter--) {
      bitOutputStream.writeBit(Bit.valueOf(((value >>> bitIter) & 1L) != 0));
    }
  }

  public static long readUnsignedLong(final BitInputStream bitInputStream, final int sizeInBits) {
    if (bitInputStream == null) throw new IllegalArgumentException("BitInputStream is null.");
    if (sizeInBits < 0) {
      throw new IllegalArgumentException(
          String.format("Size cannot be negative. Size: %d", sizeInBits));
    }
    for (int bitIter = sizeInBits; bitIter > 64; bitIter--) {
      if (bitInputStream.readBit().value()) {
        throw new IllegalArgumentException(
            String.format("Value does not fit in 64 bits. Width: %d", sizeInBits));
      }
    }
    final int bitsToRead = Math.min(sizeInBits, 64);
    long value = 0;
    for (int bitIter = 0; bitIter < bitsToRead; bitIter++) {
      value = (value << 1) | bitInputStream.readBit().intValue();
    }
    return value;
  }
}

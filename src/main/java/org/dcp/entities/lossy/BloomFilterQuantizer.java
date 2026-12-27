/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/** Bloom filter membership quantizer with serde of its bit table. */
public class BloomFilterQuantizer {

  private final int bitCount;
  private final int hashCount;
  private final byte[] bits;

  public BloomFilterQuantizer(final int bitCount, final int hashCount) {
    if (bitCount < 1) {
      throw new IllegalArgumentException(String.format("Bit count must be positive: %d", bitCount));
    }
    if (hashCount < 1) {
      throw new IllegalArgumentException(
          String.format("Hash count must be positive: %d", hashCount));
    }
    this.bitCount = bitCount;
    this.hashCount = hashCount;
    this.bits = new byte[(bitCount + 7) / 8];
  }

  public void add(final long value) {
    for (int hashIter = 0; hashIter < hashCount; hashIter++) {
      final int position = position(value, hashIter);
      bits[position >>> 3] |= (byte) (1 << (position & 7));
    }
  }

  public boolean mightContain(final long value) {
    for (int hashIter = 0; hashIter < hashCount; hashIter++) {
      final int position = position(value, hashIter);
      if ((bits[position >>> 3] & (1 << (position & 7))) == 0) {
        return false;
      }
    }
    return true;
  }

  private int position(final long value, final int hashIter) {
    long mixed = value + (hashIter + 1) * 0x9E3779B97F4A7C15L;
    mixed ^= mixed >>> 33;
    mixed *= 0xFF51AFD7ED558CCDL;
    mixed ^= mixed >>> 33;
    return (int) Long.remainderUnsigned(mixed, bitCount);
  }

  public byte[] encode() {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    writeInt32(output, bitCount);
    writeInt32(output, hashCount);
    writeInt32(output, bits.length);
    output.write(bits, 0, bits.length);
    return output.toByteArray();
  }

  public static BloomFilterQuantizer decode(final byte[] encoded) {
    if (encoded == null || encoded.length < 12) {
      throw new IllegalArgumentException("Invalid Bloom filter encoding.");
    }
    final int bitCount = readInt32(encoded, 0);
    final int hashCount = readInt32(encoded, 4);
    final int byteLength = readInt32(encoded, 8);
    final BloomFilterQuantizer decoded = new BloomFilterQuantizer(bitCount, hashCount);
    if (byteLength != decoded.bits.length || encoded.length != 12 + byteLength) {
      throw new IllegalArgumentException("Bloom filter bit table length mismatch.");
    }
    System.arraycopy(encoded, 12, decoded.bits, 0, byteLength);
    return decoded;
  }

  public byte[] bits() {
    return Arrays.copyOf(bits, bits.length);
  }

  private static void writeInt32(final ByteArrayOutputStream output, final int value) {
    output.write((value >>> 24) & 0xFF);
    output.write((value >>> 16) & 0xFF);
    output.write((value >>> 8) & 0xFF);
    output.write(value & 0xFF);
  }

  private static int readInt32(final byte[] data, final int offset) {
    return ((data[offset] & 0xFF) << 24)
        | ((data[offset + 1] & 0xFF) << 16)
        | ((data[offset + 2] & 0xFF) << 8)
        | (data[offset + 3] & 0xFF);
  }
}

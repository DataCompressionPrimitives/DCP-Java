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
package org.dcp.entities.lossy;

import static org.dcp.entities.Constants.BITS_IN_AN_INT;

import java.util.Arrays;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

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
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    final BitOutputStream bitOutputStream = output;
    new UnsignedInteger(bitCount, BITS_IN_AN_INT).writeTo(bitOutputStream);
    new UnsignedInteger(hashCount, BITS_IN_AN_INT).writeTo(bitOutputStream);
    for (int bitIndex = 0; bitIndex < bitCount; bitIndex++) {
      final boolean bitValue = (bits[bitIndex >>> 3] & (1 << (bitIndex & 7))) != 0;
      bitOutputStream.writeBit(bitValue ? Bit.TRUE : Bit.FALSE);
    }
    bitOutputStream.flushBits();
    return output.toByteArray();
  }

  public static BloomFilterQuantizer decode(final byte[] encoded) {
    if (encoded == null || encoded.length < 8) {
      throw new IllegalArgumentException("Invalid Bloom filter encoding.");
    }
    final BitInputStream bitInputStream = new ByteArrayBitInputStream(encoded);
    final long bitCountLong = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
    final long hashCountLong = new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
    if (bitCountLong <= 0 || bitCountLong > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Invalid Bloom filter bit count: %d", bitCountLong));
    }
    if (hashCountLong <= 0 || hashCountLong > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Invalid Bloom filter hash count: %d", hashCountLong));
    }
    final int bitCount = (int) bitCountLong;
    final int hashCount = (int) hashCountLong;
    final int byteLength = (bitCount + 7) / 8;
    if (encoded.length != 8 + byteLength) {
      throw new IllegalArgumentException("Bloom filter bit table length mismatch.");
    }
    final BloomFilterQuantizer decoded = new BloomFilterQuantizer(bitCount, hashCount);
    for (int bitIndex = 0; bitIndex < bitCount; bitIndex++) {
      if (bitInputStream.readBit().value()) {
        decoded.bits[bitIndex >>> 3] |= (byte) (1 << (bitIndex & 7));
      }
    }
    return decoded;
  }

  public byte[] bits() {
    return Arrays.copyOf(bits, bits.length);
  }
}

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
package org.dcp.entities.primitives;

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Even-Rodeh coded non-negative integer.
 *
 * <p>Values 0..3 are written as 3-bit binary values. Larger values prepend a chain of bit lengths
 * terminated by a zero bit.
 */
public class EvenRodehInteger implements BitStreamSerializable<EvenRodehInteger> {

  private final long integralValue;

  public EvenRodehInteger(final long integralValue) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    this.integralValue = integralValue;
  }

  public EvenRodehInteger() {
    this(0);
  }

  private static int bitLengthOf(final long value) {
    return 64 - Long.numberOfLeadingZeros(value);
  }

  private static List<Long> encodeChain(final long value) {
    final List<Long> chain = new ArrayList<>();
    long currentValue = value;
    while (currentValue > 3) {
      chain.add(currentValue);
      currentValue = bitLengthOf(currentValue);
    }
    return chain;
  }

  public static int sizeInBitsForValue(final long value) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (value <= 3) return 3;
    final List<Long> chain = encodeChain(value);
    int totalBits = 3 + 1; // 3-bit inner value + terminator zero
    for (int chainIter = 0; chainIter < chain.size() - 1; chainIter++) {
      totalBits += bitLengthOf(chain.get(chainIter));
    }
    return totalBits;
  }

  public long value() {
    return integralValue;
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue);
  }

  @Override
  public EvenRodehInteger readFrom(final BitInputStream bitInputStream) {
    long value = BitUtil.readUnsignedLong(bitInputStream, 3);
    if (value > 3) {
      while (true) {
        final Bit continuationBit = bitInputStream.readBit();
        if (!continuationBit.value()) {
          break;
        }
        if (value > 63) {
          throw new IllegalArgumentException("Even-Rodeh value out of range.");
        }
        final int bitsToRead = (int) value - 1;
        if (bitsToRead > 62) {
          throw new IllegalArgumentException("Even-Rodeh value out of range.");
        }
        final long nextBits = BitUtil.readUnsignedLong(bitInputStream, bitsToRead);
        value = (1L << bitsToRead) | nextBits;
      }
    }
    return new EvenRodehInteger(value);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    if (integralValue <= 3) {
      BitUtil.writeUnsignedLong(bitOutputStream, integralValue, 3);
      return;
    }
    final List<Long> chain = encodeChain(integralValue);
    final long innerValue = chain.remove(chain.size() - 1);
    BitUtil.writeUnsignedLong(bitOutputStream, innerValue, 3);
    for (int chainIter = chain.size() - 1; chainIter >= 0; chainIter--) {
      final long currentValue = chain.get(chainIter);
      final int bitsToWrite = bitLengthOf(currentValue) - 1;
      bitOutputStream.writeBit(Bit.TRUE);
      BitUtil.writeUnsignedLong(bitOutputStream, currentValue, bitsToWrite);
    }
    bitOutputStream.writeBit(Bit.FALSE);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof EvenRodehInteger) {
      return ((EvenRodehInteger) other).value() == this.value();
    } else if (other instanceof Number) {
      return this.value() == ((Number) other).longValue();
    }
    return false;
  }

  @Override
  public String toString() {
    return String.valueOf(integralValue);
  }
}

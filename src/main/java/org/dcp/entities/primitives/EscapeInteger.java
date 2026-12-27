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

import java.util.Arrays;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Escape coded non-negative integer using a sequence of fixed-width blocks.
 *
 * <p>Each block except the last reserves the all-ones value as an escape marker and encodes the
 * remaining values inline. The last block uses all values and terminates the code.
 */
public class EscapeInteger implements BitStreamSerializable<EscapeInteger> {

  private final long integralValue;
  private final int[] blockBits;

  public EscapeInteger(final long integralValue, final int... blockBits) {
    if (integralValue < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", integralValue));
    }
    if (blockBits == null || blockBits.length == 0) {
      throw new IllegalArgumentException("At least one block width is required.");
    }
    final int[] blockBitsCopy = Arrays.copyOf(blockBits, blockBits.length);
    for (final int bits : blockBitsCopy) {
      if (bits < 1 || bits > 63) {
        throw new IllegalArgumentException(
            String.format("Block width must be in range 1-63. Width: %d", bits));
      }
    }
    this.integralValue = integralValue;
    this.blockBits = blockBitsCopy;
  }

  private static long maximumValue(final int bits) {
    return (1L << bits) - 1;
  }

  public long value() {
    return integralValue;
  }

  public int[] getBlockBits() {
    return Arrays.copyOf(blockBits, blockBits.length);
  }

  public static long sizeInBitsForValue(final long value, final int... blockBits) {
    if (value < 0) {
      throw new IllegalArgumentException(
          String.format("Unsigned numbers cannot be negative. Value: %d", value));
    }
    if (blockBits == null || blockBits.length == 0) {
      throw new IllegalArgumentException("At least one block width is required.");
    }
    for (final int bits : blockBits) {
      if (bits < 1 || bits > 63) {
        throw new IllegalArgumentException(
            String.format("Block width must be in range 1-63. Width: %d", bits));
      }
    }
    long remaining = value;
    long totalBits = 0;
    for (int blockIter = 0; blockIter < blockBits.length; blockIter++) {
      final int bits = blockBits[blockIter];
      final long maxValue = maximumValue(bits);
      final boolean lastBlock = (blockIter == blockBits.length - 1);
      final long maxData = lastBlock ? maxValue : maxValue - 1;
      totalBits += bits;
      if (remaining <= maxData) {
        return totalBits;
      }
      if (lastBlock) {
        throw new IllegalArgumentException("Value too large for configured Escape blocks.");
      }
      remaining -= maxValue;
    }
    throw new IllegalArgumentException("Value too large for configured Escape blocks.");
  }

  public long getSizeInBits() {
    return sizeInBitsForValue(integralValue, blockBits);
  }

  @Override
  public EscapeInteger readFrom(final BitInputStream bitInputStream) {
    long minimumValue = 0;
    for (int blockIter = 0; blockIter < blockBits.length; blockIter++) {
      final int bits = blockBits[blockIter];
      final long maxValue = maximumValue(bits);
      final boolean lastBlock = (blockIter == blockBits.length - 1);
      final long chunk = BitUtil.readUnsignedLong(bitInputStream, bits);
      if (!lastBlock && chunk == maxValue) {
        minimumValue = Math.addExact(minimumValue, maxValue);
        continue;
      }
      final long decodedValue = Math.addExact(minimumValue, chunk);
      return new EscapeInteger(decodedValue, blockBits);
    }
    throw new IllegalArgumentException("Escape code did not terminate within configured blocks.");
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    long remaining = integralValue;
    for (int blockIter = 0; blockIter < blockBits.length; blockIter++) {
      final int bits = blockBits[blockIter];
      final long maxValue = maximumValue(bits);
      final boolean lastBlock = (blockIter == blockBits.length - 1);
      final long maxData = lastBlock ? maxValue : maxValue - 1;
      if (remaining <= maxData) {
        BitUtil.writeUnsignedLong(bitOutputStream, remaining, bits);
        return;
      }
      BitUtil.writeUnsignedLong(bitOutputStream, maxValue, bits);
      remaining -= maxValue;
    }
    throw new IllegalArgumentException("Value too large for configured Escape blocks.");
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (other == null) return false;

    if (other instanceof EscapeInteger) {
      return ((EscapeInteger) other).value() == this.value();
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

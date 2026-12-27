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

import static org.dcp.entities.Constants.BITS_IN_A_SHORT;

import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** HyperLogLog cardinality estimator with register SerDe. */
public class HyperLogLog {

  private final int precision;
  private final byte[] registers;

  public HyperLogLog(final int precision) {
    if (precision < 4 || precision > 16) {
      throw new IllegalArgumentException(
          String.format("Precision must be in range 4-16: %d", precision));
    }
    this.precision = precision;
    this.registers = new byte[1 << precision];
  }

  public void add(final long value) {
    final long hashed = mix64(value);
    final int index = (int) (hashed >>> (64 - precision));
    final long remaining = hashed << precision;
    final int leadingZeros =
        remaining == 0 ? 64 - precision + 1 : Long.numberOfLeadingZeros(remaining) + 1;
    if (leadingZeros > (registers[index] & 0xFF)) {
      registers[index] = (byte) Math.min(255, leadingZeros);
    }
  }

  public double estimate() {
    final int registerCount = registers.length;
    double alpha;
    if (registerCount == 16) {
      alpha = 0.673;
    } else if (registerCount == 32) {
      alpha = 0.697;
    } else if (registerCount == 64) {
      alpha = 0.709;
    } else {
      alpha = 0.7213 / (1.0 + 1.079 / registerCount);
    }
    double sum = 0.0;
    int zeroCount = 0;
    for (final byte register : registers) {
      final int value = register & 0xFF;
      sum += 1.0 / (1L << value);
      if (value == 0) zeroCount++;
    }
    double estimate = alpha * registerCount * registerCount / sum;
    if (estimate <= 2.5 * registerCount && zeroCount > 0) {
      estimate = registerCount * Math.log((double) registerCount / zeroCount);
    }
    return estimate;
  }

  public byte[] encode() {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new UnsignedInteger(precision, BITS_IN_A_SHORT).writeTo(output);
    BitStreamCodecSupport.writeBytes(output, registers);
    return output.toByteArray();
  }

  public static HyperLogLog decode(final byte[] encoded) {
    if (encoded == null || encoded.length < 2) {
      throw new IllegalArgumentException("Invalid HyperLogLog encoding.");
    }
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final int precision = (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(input).value();
    final HyperLogLog decoded = new HyperLogLog(precision);
    if (encoded.length != 2 + decoded.registers.length) {
      throw new IllegalArgumentException("HyperLogLog register length mismatch.");
    }
    final byte[] readRegisters = BitStreamCodecSupport.readBytes(input, decoded.registers.length);
    System.arraycopy(readRegisters, 0, decoded.registers, 0, readRegisters.length);
    return decoded;
  }

  private static long mix64(long value) {
    value ^= value >>> 33;
    value *= 0xFF51AFD7ED558CCDL;
    value ^= value >>> 33;
    value *= 0xC4CEB9FE1A85EC53L;
    value ^= value >>> 33;
    return value;
  }
}

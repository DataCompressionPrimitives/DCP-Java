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

import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.Integer;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Shared bit-stream helpers built on the core serializable primitives. */
final class LossyCodecSupport {

  private LossyCodecSupport() {}

  static void writeInt(final BitOutputStream bitOutputStream, final int value) {
    new Integer(value, 32).writeTo(bitOutputStream);
  }

  static int readInt(final BitInputStream bitInputStream) {
    return (int) new Integer(32).readFrom(bitInputStream).value();
  }

  static void writeDouble(final BitOutputStream bitOutputStream, final double value) {
    new Decimal(value).writeTo(bitOutputStream);
  }

  static double readDouble(final BitInputStream bitInputStream) {
    return new Decimal().readFrom(bitInputStream).doubleValue();
  }

  static void writeDoubles(final BitOutputStream bitOutputStream, final double[] values) {
    writeInt(bitOutputStream, values.length);
    for (final double value : values) {
      writeDouble(bitOutputStream, value);
    }
  }

  static double[] readDoubles(final BitInputStream bitInputStream) {
    final int count = readInt(bitInputStream);
    if (count < 0) {
      throw new IllegalArgumentException(String.format("Negative value count: %d", count));
    }
    final double[] values = new double[count];
    for (int index = 0; index < count; index++) {
      values[index] = readDouble(bitInputStream);
    }
    return values;
  }

  static void writeUnsigned(
      final BitOutputStream bitOutputStream, final long value, final int sizeInBits) {
    new UnsignedInteger(value, sizeInBits).writeTo(bitOutputStream);
  }

  static long readUnsigned(final BitInputStream bitInputStream, final int sizeInBits) {
    return new UnsignedInteger(sizeInBits).readFrom(bitInputStream).value();
  }
}

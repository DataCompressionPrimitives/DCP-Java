/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

final class LossyCodecSupport {

  private LossyCodecSupport() {}

  static BitOutputStream outputStream(final ByteArrayOutputStream byteArrayOutputStream) {
    return new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
  }

  static BitInputStream inputStream(final byte[] encoded) {
    return new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
  }

  static void writeInt32(final BitOutputStream bitOutputStream, final int value) {
    BitUtil.writeUnsignedLong(bitOutputStream, value & 0xFFFFFFFFL, 32);
  }

  static int readInt32(final BitInputStream bitInputStream) {
    return (int) BitUtil.readUnsignedLong(bitInputStream, 32);
  }

  static void writeDouble(final BitOutputStream bitOutputStream, final double value) {
    BitUtil.writeUnsignedLong(bitOutputStream, Double.doubleToRawLongBits(value), 64);
  }

  static double readDouble(final BitInputStream bitInputStream) {
    return Double.longBitsToDouble(BitUtil.readUnsignedLong(bitInputStream, 64));
  }

  static void writeDoubles(final BitOutputStream bitOutputStream, final double[] values) {
    writeInt32(bitOutputStream, values.length);
    for (final double value : values) {
      writeDouble(bitOutputStream, value);
    }
  }

  static double[] readDoubles(final BitInputStream bitInputStream) {
    final int count = readInt32(bitInputStream);
    if (count < 0) {
      throw new IllegalArgumentException(String.format("Negative value count: %d", count));
    }
    final double[] values = new double[count];
    for (int index = 0; index < count; index++) {
      values[index] = readDouble(bitInputStream);
    }
    return values;
  }

  static byte[] finish(final ByteArrayOutputStream output, final BitOutputStream bitOutputStream) {
    bitOutputStream.flushBits();
    return output.toByteArray();
  }
}

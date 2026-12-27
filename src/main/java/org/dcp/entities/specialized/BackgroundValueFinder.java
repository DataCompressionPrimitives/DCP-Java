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
package org.dcp.entities.specialized;

/** Finds the dominant background byte and optional foreground positions in a frame. */
public final class BackgroundValueFinder {

  private BackgroundValueFinder() {}

  public static byte findBackgroundValue(final byte[] data) {
    if (data == null || data.length == 0) {
      throw new IllegalArgumentException("Data must not be empty.");
    }
    final int[] counts = new int[256];
    for (final byte value : data) {
      counts[value & 0xFF]++;
    }
    int bestValue = 0;
    for (int symbol = 1; symbol < 256; symbol++) {
      if (counts[symbol] > counts[bestValue]) {
        bestValue = symbol;
      }
    }
    return (byte) bestValue;
  }

  public static int countBackground(final byte[] data, final byte background) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    int count = 0;
    for (final byte value : data) {
      if (value == background) count++;
    }
    return count;
  }

  public static int[] findForegroundIndices(final byte[] data, final byte background) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    int foregroundCount = 0;
    for (final byte value : data) {
      if (value != background) foregroundCount++;
    }
    final int[] indices = new int[foregroundCount];
    int position = 0;
    for (int index = 0; index < data.length; index++) {
      if (data[index] != background) {
        indices[position++] = index;
      }
    }
    return indices;
  }
}

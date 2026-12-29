/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

import java.util.ArrayList;
import java.util.List;

/** Content-defined chunking using a polynomial rolling hash boundary condition. */
public final class ContentDefinedChunker {

  public static final class Chunk {
    public final int offset;
    public final int length;

    Chunk(final int offset, final int length) {
      this.offset = offset;
      this.length = length;
    }
  }

  private ContentDefinedChunker() {}

  public static List<Chunk> chunk(
      final byte[] data,
      final int minimumChunkSize,
      final int maximumChunkSize,
      final int averageChunkSize,
      final long base) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (minimumChunkSize < 1 || maximumChunkSize < minimumChunkSize) {
      throw new IllegalArgumentException("Invalid content-defined chunk bounds.");
    }
    if (averageChunkSize < 1 || (averageChunkSize & (averageChunkSize - 1)) != 0) {
      throw new IllegalArgumentException("Average chunk size must be a power of two.");
    }
    final int mask = averageChunkSize - 1;
    final int windowSize = Math.min(32, minimumChunkSize);
    final List<Chunk> chunks = new ArrayList<>();
    int start = 0;
    while (start < data.length) {
      final int limit = Math.min(data.length, start + maximumChunkSize);
      final RollingHash rolling = new RollingHash(windowSize, base);
      int end = limit;
      for (int position = start; position < limit; position++) {
        if (position - start < windowSize) {
          rolling.append(data[position]);
        } else {
          rolling.slide(data[position - windowSize], data[position]);
        }
        final int length = position - start + 1;
        if (length >= minimumChunkSize
            && ((rolling.value() & mask) == 0 || length == maximumChunkSize)) {
          end = position + 1;
          break;
        }
      }
      chunks.add(new Chunk(start, end - start));
      start = end;
    }
    return chunks;
  }
}

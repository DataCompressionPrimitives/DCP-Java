/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.array;

import java.util.Map;
import java.util.TreeMap;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Shared sorted sparse-entry serialization for indexed and bounded sparse arrays. */
final class SparseArraySupport {

  private SparseArraySupport() {}

  static <T extends BitStreamSerializable<T>> void writeEntries(
      final BitOutputStream output, final TreeMap<Integer, T> entries) {
    new UnsignedInteger(entries.size(), 32).writeTo(output);
    for (final Map.Entry<Integer, T> entry : entries.entrySet()) {
      new UnsignedInteger(entry.getKey(), 32).writeTo(output);
      entry.getValue().writeTo(output);
    }
  }

  static <T extends BitStreamSerializable<T>> TreeMap<Integer, T> readEntries(
      final BitInputStream input, final T prototype, final long maximumIndexExclusive) {
    final long count = new UnsignedInteger(32).readFrom(input).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Sparse count out of range: %d", count));
    }
    final TreeMap<Integer, T> entries = new TreeMap<>();
    for (int entryIter = 0; entryIter < count; entryIter++) {
      final long indexLong = new UnsignedInteger(32).readFrom(input).value();
      if (indexLong < 0 || indexLong >= maximumIndexExclusive) {
        throw new IllegalArgumentException(
            String.format("Sparse index out of range: %d", indexLong));
      }
      entries.put((int) indexLong, prototype.readFrom(input));
    }
    return entries;
  }
}

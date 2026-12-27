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
package org.dcp.entities.array;

import java.util.Map;
import java.util.TreeMap;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Sparse indexing array mapping non-negative integer indices to serializable values. */
public class IndexedArray<T extends BitStreamSerializable<T>>
    implements BitStreamSerializable<IndexedArray<T>> {

  private final T prototype;
  private final TreeMap<Integer, T> entries = new TreeMap<>();

  public IndexedArray(final T prototype) {
    if (prototype == null) throw new IllegalArgumentException("Prototype must not be null.");
    this.prototype = prototype;
  }

  public void put(final int index, final T value) {
    if (index < 0) {
      throw new IllegalArgumentException(String.format("Index cannot be negative: %d", index));
    }
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    entries.put(index, value);
  }

  public T get(final int index) {
    return entries.get(index);
  }

  public T remove(final int index) {
    return entries.remove(index);
  }

  public boolean containsIndex(final int index) {
    return entries.containsKey(index);
  }

  public int size() {
    return entries.size();
  }

  public Map<Integer, T> entries() {
    return java.util.Collections.unmodifiableMap(entries);
  }

  @Override
  public IndexedArray<T> readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Array count out of range: %d", count));
    }
    final IndexedArray<T> decoded = new IndexedArray<>(prototype);
    for (int entryIter = 0; entryIter < count; entryIter++) {
      final long indexLong = new UnsignedInteger(32).readFrom(bitInputStream).value();
      if (indexLong < 0 || indexLong > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(String.format("Index out of range: %d", indexLong));
      }
      decoded.put((int) indexLong, prototype.readFrom(bitInputStream));
    }
    return decoded;
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(entries.size(), 32).writeTo(bitOutputStream);
    for (final Map.Entry<Integer, T> entry : entries.entrySet()) {
      new UnsignedInteger(entry.getKey(), 32).writeTo(bitOutputStream);
      entry.getValue().writeTo(bitOutputStream);
    }
  }
}

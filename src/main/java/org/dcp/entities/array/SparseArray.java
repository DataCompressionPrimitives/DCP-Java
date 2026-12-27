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

/** Sparse fixed-length array with a default value and serialized non-default entries. */
public class SparseArray<T extends BitStreamSerializable<T>>
    implements BitStreamSerializable<SparseArray<T>> {

  private final T prototype;
  private final int length;
  private final T defaultValue;
  private final TreeMap<Integer, T> entries = new TreeMap<>();

  public SparseArray(final T prototype, final int length, final T defaultValue) {
    if (prototype == null) throw new IllegalArgumentException("Prototype must not be null.");
    if (defaultValue == null) throw new IllegalArgumentException("Default must not be null.");
    if (length < 0) {
      throw new IllegalArgumentException(String.format("Length cannot be negative: %d", length));
    }
    this.prototype = prototype;
    this.length = length;
    this.defaultValue = defaultValue;
  }

  public SparseArray(final T prototype) {
    this(prototype, 0, prototype);
  }

  private SparseArray(
      final T prototype,
      final int length,
      final T defaultValue,
      final TreeMap<Integer, T> entries) {
    this(prototype, length, defaultValue);
    this.entries.putAll(entries);
  }

  public int length() {
    return length;
  }

  public T get(final int index) {
    if (index < 0 || index >= length) {
      throw new IndexOutOfBoundsException(
          String.format("Index out of range. Index: %d Length: %d", index, length));
    }
    final T value = entries.get(index);
    return value == null ? defaultValue : value;
  }

  public void set(final int index, final T value) {
    if (index < 0 || index >= length) {
      throw new IndexOutOfBoundsException(
          String.format("Index out of range. Index: %d Length: %d", index, length));
    }
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    if (value.equals(defaultValue)) {
      entries.remove(index);
    } else {
      entries.put(index, value);
    }
  }

  public int sparseSize() {
    return entries.size();
  }

  public Map<Integer, T> entries() {
    return java.util.Collections.unmodifiableMap(entries);
  }

  @Override
  public SparseArray<T> readFrom(final BitInputStream bitInputStream) {
    final long decodedLength = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (decodedLength < 0 || decodedLength > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Sparse array length out of range: %d", decodedLength));
    }
    final T decodedDefault = prototype.readFrom(bitInputStream);
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Sparse count out of range: %d", count));
    }
    final TreeMap<Integer, T> decodedEntries = new TreeMap<>();
    for (int entryIter = 0; entryIter < count; entryIter++) {
      final long indexLong = new UnsignedInteger(32).readFrom(bitInputStream).value();
      if (indexLong < 0 || indexLong >= decodedLength) {
        throw new IllegalArgumentException(
            String.format("Sparse index out of range: %d", indexLong));
      }
      decodedEntries.put((int) indexLong, prototype.readFrom(bitInputStream));
    }
    return new SparseArray<>(prototype, (int) decodedLength, decodedDefault, decodedEntries);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(length, 32).writeTo(bitOutputStream);
    defaultValue.writeTo(bitOutputStream);
    new UnsignedInteger(entries.size(), 32).writeTo(bitOutputStream);
    for (final Map.Entry<Integer, T> entry : entries.entrySet()) {
      new UnsignedInteger(entry.getKey(), 32).writeTo(bitOutputStream);
      entry.getValue().writeTo(bitOutputStream);
    }
  }
}

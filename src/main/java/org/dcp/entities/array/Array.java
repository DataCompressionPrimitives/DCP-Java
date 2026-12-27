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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Fixed-sequence array of {@link BitStreamSerializable} elements with binary SerDe. */
public class Array<T extends BitStreamSerializable<T>>
    implements BitStreamSerializable<Array<T>>, Iterable<T> {

  private final T prototype;
  private final List<T> values;

  public Array(final T prototype, final List<T> values) {
    if (prototype == null) throw new IllegalArgumentException("Prototype must not be null.");
    if (values == null) throw new IllegalArgumentException("Values must not be null.");
    this.prototype = prototype;
    this.values = new ArrayList<>(values);
  }

  public Array(final T prototype, final T... values) {
    this(prototype, java.util.Arrays.asList(values));
  }

  public Array(final T prototype) {
    this(prototype, new ArrayList<T>());
  }

  public int size() {
    return values.size();
  }

  public T get(final int index) {
    return values.get(index);
  }

  public void add(final T value) {
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    values.add(value);
  }

  public List<T> values() {
    return Collections.unmodifiableList(values);
  }

  @Override
  public Iterator<T> iterator() {
    return Collections.unmodifiableList(values).iterator();
  }

  @Override
  public Array<T> readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Array count out of range: %d", count));
    }
    final List<T> decodedValues = new ArrayList<>((int) count);
    for (int index = 0; index < count; index++) {
      decodedValues.add(prototype.readFrom(bitInputStream));
    }
    return new Array<>(prototype, decodedValues);
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(values.size(), 32).writeTo(bitOutputStream);
    for (final T value : values) {
      value.writeTo(bitOutputStream);
    }
  }
}

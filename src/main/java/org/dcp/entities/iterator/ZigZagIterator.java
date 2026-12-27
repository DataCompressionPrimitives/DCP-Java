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
package org.dcp.entities.iterator;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterator over signed integers in ZigZag order: 0, -1, 1, -2, 2, -3, 3, ...
 *
 * <p>The emitted signed value at sequence position {@code i} is exactly the unsigned ZigZag code
 * {@code i}; {@link #zigZagEncode(long)} and {@link #zigZagDecode(long)} expose the mapping.
 */
public class ZigZagIterator implements Iterator<Long> {

  private long index = 0;
  private final long limit;

  public ZigZagIterator() {
    this(Long.MAX_VALUE);
  }

  public ZigZagIterator(final long limit) {
    if (limit < 0) {
      throw new IllegalArgumentException(
          String.format("Limit cannot be negative. Limit: %d", limit));
    }
    this.limit = limit;
  }

  public static long zigZagEncode(final long value) {
    return (value << 1) ^ (value >> 63);
  }

  public static long zigZagDecode(final long encodedValue) {
    return (encodedValue >>> 1) ^ -(encodedValue & 1L);
  }

  @Override
  public boolean hasNext() {
    return index < limit;
  }

  @Override
  public Long next() {
    if (!hasNext()) {
      throw new NoSuchElementException("ZigZag iterator exhausted.");
    }
    final long encoded = index++;
    return zigZagDecode(encoded);
  }
}

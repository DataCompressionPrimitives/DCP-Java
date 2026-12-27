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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Interleaves multiple iterables in round-robin chunks of a configurable size.
 *
 * <p>With chunk size 1 this yields one element from each source in turn, skipping exhausted
 * sources. Larger chunk sizes emit that many consecutive elements from each source before moving to
 * the next one.
 */
public class InterleavingIterator<T> implements Iterator<T> {

  private final List<Iterator<? extends T>> iterators = new ArrayList<>();
  private final int chunkSize;
  private int currentSource = -1;
  private int remainingInChunk = 0;

  @SafeVarargs
  public InterleavingIterator(final int chunkSize, final Iterable<? extends T>... sources) {
    if (chunkSize < 1) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be >= 1. ChunkSize: %d", chunkSize));
    }
    if (sources == null) {
      throw new IllegalArgumentException("Sources must not be null.");
    }
    for (final Iterable<? extends T> source : sources) {
      if (source == null) {
        throw new IllegalArgumentException("Source must not be null.");
      }
      iterators.add(source.iterator());
    }
    this.chunkSize = chunkSize;
  }

  public InterleavingIterator(
      final int chunkSize, final List<? extends Iterable<? extends T>> sources) {
    if (chunkSize < 1) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be >= 1. ChunkSize: %d", chunkSize));
    }
    if (sources == null) {
      throw new IllegalArgumentException("Sources must not be null.");
    }
    for (final Iterable<? extends T> source : sources) {
      if (source == null) {
        throw new IllegalArgumentException("Source must not be null.");
      }
      iterators.add(source.iterator());
    }
    this.chunkSize = chunkSize;
  }

  private boolean advanceToAvailable() {
    if (iterators.isEmpty()) return false;
    if (remainingInChunk > 0 && iterators.get(currentSource).hasNext()) {
      return true;
    }
    for (int attempt = 0; attempt < iterators.size(); attempt++) {
      currentSource = (currentSource + 1) % iterators.size();
      if (iterators.get(currentSource).hasNext()) {
        remainingInChunk = chunkSize;
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean hasNext() {
    return advanceToAvailable();
  }

  @Override
  public T next() {
    if (!advanceToAvailable()) {
      throw new NoSuchElementException("Interleaving iterator exhausted.");
    }
    remainingInChunk--;
    return iterators.get(currentSource).next();
  }
}

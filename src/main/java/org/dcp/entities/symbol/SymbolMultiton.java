/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Multiton registry for unique {@link Symbol} instances.
 *
 * <p>Each key owns exactly one symbol instance and each registered symbol maps back to exactly one
 * key, providing a stable key-to-symbol and symbol-to-key bijection.
 */
public final class SymbolMultiton<K, S extends Symbol> implements Iterable<S> {

  private final Function<K, S> creator;
  private final Map<K, S> symbolByKey = new LinkedHashMap<>();
  private final IdentityHashMap<S, K> keyBySymbol = new IdentityHashMap<>();

  public SymbolMultiton(final Function<K, S> creator) {
    if (creator == null) {
      throw new IllegalArgumentException("Symbol creator must not be null.");
    }
    this.creator = creator;
  }

  public synchronized S intern(final K key) {
    if (key == null) {
      throw new IllegalArgumentException("Symbol key must not be null.");
    }
    final S existing = symbolByKey.get(key);
    if (existing != null) {
      return existing;
    }
    final S created = creator.apply(key);
    if (created == null) {
      throw new IllegalArgumentException("Symbol creator returned null.");
    }
    if (keyBySymbol.containsKey(created)) {
      throw new IllegalArgumentException("Symbol creator reused an existing symbol.");
    }
    symbolByKey.put(key, created);
    keyBySymbol.put(created, key);
    return created;
  }

  public synchronized S get(final K key) {
    return symbolByKey.get(key);
  }

  public synchronized K keyOf(final S symbol) {
    if (!keyBySymbol.containsKey(symbol)) {
      throw new IllegalArgumentException("Symbol is not registered in this multiton.");
    }
    return keyBySymbol.get(symbol);
  }

  public synchronized boolean contains(final S symbol) {
    return keyBySymbol.containsKey(symbol);
  }

  public synchronized boolean containsKey(final K key) {
    return symbolByKey.containsKey(key);
  }

  public synchronized int size() {
    return symbolByKey.size();
  }

  public synchronized List<S> symbols() {
    return new ArrayList<>(symbolByKey.values());
  }

  @Override
  public synchronized Iterator<S> iterator() {
    return symbols().iterator();
  }

  public Iterator<S> iterator(final Iterator<K> keys) {
    return new SymbolIterator<>(this, keys);
  }
}

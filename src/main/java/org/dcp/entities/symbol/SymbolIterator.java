/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.util.Iterator;

/** Lazily interns a key iterator through a {@link SymbolMultiton}. */
public final class SymbolIterator<K, S extends Symbol> implements Iterator<S> {

  private final SymbolMultiton<K, S> multiton;
  private final Iterator<K> keys;

  public SymbolIterator(final SymbolMultiton<K, S> multiton, final Iterator<K> keys) {
    if (multiton == null || keys == null) {
      throw new IllegalArgumentException("Multiton and key iterator must not be null.");
    }
    this.multiton = multiton;
    this.keys = keys;
  }

  @Override
  public boolean hasNext() {
    return keys.hasNext();
  }

  @Override
  public S next() {
    return multiton.intern(keys.next());
  }
}

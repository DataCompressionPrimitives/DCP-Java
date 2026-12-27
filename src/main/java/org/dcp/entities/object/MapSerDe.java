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
package org.dcp.entities.object;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** SerDe for maps whose keys and values implement {@link BitStreamSerializable}. */
public class MapSerDe<K extends BitStreamSerializable<K>, V extends BitStreamSerializable<V>>
    implements BitStreamSerializable<MapSerDe<K, V>> {

  private final K keyPrototype;
  private final V valuePrototype;
  private final LinkedHashMap<K, V> entries = new LinkedHashMap<>();

  public MapSerDe(final K keyPrototype, final V valuePrototype) {
    if (keyPrototype == null) throw new IllegalArgumentException("Key prototype must not be null.");
    if (valuePrototype == null) {
      throw new IllegalArgumentException("Value prototype must not be null.");
    }
    this.keyPrototype = keyPrototype;
    this.valuePrototype = valuePrototype;
  }

  public V put(final K key, final V value) {
    if (key == null || value == null) {
      throw new IllegalArgumentException("Map key and value must not be null.");
    }
    return entries.put(key, value);
  }

  public V get(final K key) {
    return entries.get(key);
  }

  public int size() {
    return entries.size();
  }

  public Set<Map.Entry<K, V>> entrySet() {
    return Collections.unmodifiableMap(entries).entrySet();
  }

  @Override
  public MapSerDe<K, V> readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Map count out of range: %d", count));
    }
    final MapSerDe<K, V> decoded = new MapSerDe<>(keyPrototype, valuePrototype);
    for (int entryIter = 0; entryIter < count; entryIter++) {
      final K key = keyPrototype.readFrom(bitInputStream);
      final V value = valuePrototype.readFrom(bitInputStream);
      decoded.put(key, value);
    }
    return decoded;
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(entries.size(), 32).writeTo(bitOutputStream);
    for (final Map.Entry<K, V> entry : entries.entrySet()) {
      entry.getKey().writeTo(bitOutputStream);
      entry.getValue().writeTo(bitOutputStream);
    }
  }
}

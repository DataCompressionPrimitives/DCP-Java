/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** String trie built on {@link Trie}{@code <Character>} with insertion-order binary SerDe. */
public class StringTrie extends Trie<Character> implements BitStreamSerializable<StringTrie> {

  private final Set<String> words = new LinkedHashSet<>();

  public StringTrie() {}

  public void insert(final String value) {
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    super.insert(toCharacters(value), value.length());
    words.add(value);
  }

  public boolean contains(final String value) {
    if (value == null) return false;
    return super.contains(toCharacters(value));
  }

  public boolean startsWith(final String prefix) {
    if (prefix == null) return false;
    return super.startsWith(toCharacters(prefix));
  }

  @Override
  public void clear() {
    super.clear();
    words.clear();
  }

  @Override
  public StringTrie readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Trie word count out of range: %d", count));
    }
    final StringTrie trie = new StringTrie();
    for (int wordIter = 0; wordIter < count; wordIter++) {
      final long byteLength = new UnsignedInteger(32).readFrom(bitInputStream).value();
      if (byteLength < 0 || byteLength > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(
            String.format("Trie word byte length out of range: %d", byteLength));
      }
      final byte[] bytes = new byte[(int) byteLength];
      for (int byteIter = 0; byteIter < bytes.length; byteIter++) {
        bytes[byteIter] = (byte) new UnsignedInteger(8).readFrom(bitInputStream).value();
      }
      trie.insert(new String(bytes, StandardCharsets.UTF_8));
    }
    return trie;
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(words.size(), 32).writeTo(bitOutputStream);
    for (final String word : words) {
      final byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
      new UnsignedInteger(bytes.length, 32).writeTo(bitOutputStream);
      for (final byte value : bytes) {
        new UnsignedInteger(value & 0xFF, 8).writeTo(bitOutputStream);
      }
    }
  }

  private static Character[] toCharacters(final String value) {
    final Character[] characters = new Character[value.length()];
    for (int index = 0; index < value.length(); index++) {
      characters[index] = value.charAt(index);
    }
    return characters;
  }
}

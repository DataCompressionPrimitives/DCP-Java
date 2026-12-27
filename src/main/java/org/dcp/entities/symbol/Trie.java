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
package org.dcp.entities.symbol;

import java.nio.charset.StandardCharsets;
import java.util.TreeMap;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** String trie supporting insertion, exact lookup, prefix lookup and binary SerDe. */
public class Trie implements BitStreamSerializable<Trie> {

  private static final class Node {
    final TreeMap<Character, Node> children = new TreeMap<>();
    boolean terminal = false;
  }

  private final Node root = new Node();
  private int size = 0;

  public Trie() {}

  public void insert(final String value) {
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    Node node = root;
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      Node child = node.children.get(character);
      if (child == null) {
        child = new Node();
        node.children.put(character, child);
      }
      node = child;
    }
    if (!node.terminal) {
      node.terminal = true;
      size++;
    }
  }

  public boolean contains(final String value) {
    final Node node = findNode(value);
    return node != null && node.terminal;
  }

  public boolean startsWith(final String prefix) {
    return findNode(prefix) != null;
  }

  private Node findNode(final String value) {
    if (value == null) return null;
    Node node = root;
    for (int index = 0; index < value.length(); index++) {
      node = node.children.get(value.charAt(index));
      if (node == null) return null;
    }
    return node;
  }

  public int size() {
    return size;
  }

  @Override
  public Trie readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Trie word count out of range: %d", count));
    }
    final Trie trie = new Trie();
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
    final java.util.List<String> words = new java.util.ArrayList<>();
    collectWords(root, new StringBuilder(), words);
    new UnsignedInteger(words.size(), 32).writeTo(bitOutputStream);
    for (final String word : words) {
      final byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
      new UnsignedInteger(bytes.length, 32).writeTo(bitOutputStream);
      for (final byte value : bytes) {
        new UnsignedInteger(value & 0xFF, 8).writeTo(bitOutputStream);
      }
    }
  }

  private static void collectWords(
      final Node node, final StringBuilder prefix, final java.util.List<String> words) {
    if (node.terminal) {
      words.add(prefix.toString());
    }
    for (final java.util.Map.Entry<Character, Node> entry : node.children.entrySet()) {
      prefix.append(entry.getKey());
      collectWords(entry.getValue(), prefix, words);
      prefix.setLength(prefix.length() - 1);
    }
  }
}

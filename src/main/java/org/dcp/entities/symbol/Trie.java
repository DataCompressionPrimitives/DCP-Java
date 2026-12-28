/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.symbol;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic token trie supporting insertion, exact lookup, prefix lookup and longest-prefix search.
 *
 * <p>Tokens can be any type, such as {@link Character} for text or {@link Byte} for binary string
 * matching. Terminal entries can optionally carry an integer code.
 */
public class Trie<T> {

  private static final class Node<T> {
    final Map<T, Node<T>> children = new LinkedHashMap<>();
    boolean terminal = false;
    int value = -1;
  }

  private final Node<T> root = new Node<>();
  private int size = 0;

  public Trie() {}

  public void insert(final T[] value) {
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    insert(value, value.length, -1);
  }

  public void insert(final T[] value, final int length) {
    insert(value, length, -1);
  }

  public void insert(final T[] value, final int length, final int code) {
    if (value == null) throw new IllegalArgumentException("Value must not be null.");
    if (length < 0 || length > value.length) {
      throw new IllegalArgumentException(String.format("Invalid sequence length: %d", length));
    }
    Node<T> node = root;
    for (int index = 0; index < length; index++) {
      final T token = value[index];
      if (token == null) {
        throw new IllegalArgumentException("Trie tokens must not be null.");
      }
      Node<T> child = node.children.get(token);
      if (child == null) {
        child = new Node<>();
        node.children.put(token, child);
      }
      node = child;
    }
    if (!node.terminal) {
      node.terminal = true;
      size++;
    }
    node.value = code;
  }

  public boolean contains(final T[] value) {
    if (value == null) return false;
    final Node<T> node = findNode(value, value.length);
    return node != null && node.terminal;
  }

  public boolean startsWith(final T[] prefix) {
    if (prefix == null) return false;
    return findNode(prefix, prefix.length) != null;
  }

  public int codeFor(final T[] value, final int length) {
    if (value == null) return -1;
    final Node<T> node = findNode(value, length);
    return node != null && node.terminal ? node.value : -1;
  }

  public int longestPrefixLength(final T[] input, final int offset) {
    if (input == null || offset < 0 || offset > input.length) {
      throw new IllegalArgumentException("Invalid input or offset.");
    }
    Node<T> node = root;
    int length = 0;
    while (offset + length < input.length) {
      final T token = input[offset + length];
      if (token == null) break;
      node = node.children.get(token);
      if (node == null) break;
      length++;
    }
    return length;
  }

  private Node<T> findNode(final T[] value, final int length) {
    if (value == null || length < 0 || length > value.length) return null;
    Node<T> node = root;
    for (int index = 0; index < length; index++) {
      final T token = value[index];
      if (token == null) return null;
      node = node.children.get(token);
      if (node == null) return null;
    }
    return node;
  }

  public void clear() {
    root.children.clear();
    size = 0;
  }

  public int size() {
    return size;
  }
}

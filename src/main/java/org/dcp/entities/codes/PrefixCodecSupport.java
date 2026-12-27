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
package org.dcp.entities.codes;

import static org.dcp.entities.Constants.BITS_IN_A_BYTE;
import static org.dcp.entities.Constants.MAXIMUM_SYMBOL_VALUE;
import static org.dcp.entities.Constants.SYMBOL_COUNT;

import org.dcp.entities.bit.Bit;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

final class PrefixCodecSupport {

  private static final int MAXIMUM_TREE_DEPTH = SYMBOL_COUNT;

  private PrefixCodecSupport() {}

  static final class Node {
    final int symbol;
    final long weight;
    final int minSymbol;
    final Node left;
    final Node right;

    private Node(
        final int symbol,
        final long weight,
        final int minSymbol,
        final Node left,
        final Node right) {
      this.symbol = symbol;
      this.weight = weight;
      this.minSymbol = minSymbol;
      this.left = left;
      this.right = right;
    }

    static Node leaf(final int symbol, final long weight) {
      return new Node(symbol, weight, symbol, null, null);
    }

    static Node internal(final Node left, final Node right) {
      return new Node(
          -1, left.weight + right.weight, Math.min(left.minSymbol, right.minSymbol), left, right);
    }

    boolean isLeaf() {
      return left == null && right == null;
    }
  }

  static void encodePayload(
      final BitOutputStream bitOutputStream, final byte[] input, final Node root) {
    if (input.length == 0) return;
    if (root == null) {
      throw new IllegalArgumentException("Tree must not be null for non-empty input.");
    }
    writeTree(bitOutputStream, root, 0);
    final String[] codePaths = buildCodePaths(root);
    for (final byte symbol : input) {
      final String codePath = codePaths[symbol & 0xFF];
      if (codePath == null) {
        throw new IllegalArgumentException(
            String.format("Symbol not present in code table. Symbol: %d", symbol & 0xFF));
      }
      for (int pathIter = 0; pathIter < codePath.length(); pathIter++) {
        bitOutputStream.writeBit(codePath.charAt(pathIter) == '1' ? Bit.TRUE : Bit.FALSE);
      }
    }
  }

  static void decodePayload(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final int length) {
    if (length == 0) return;
    final Node root = readTree(bitInputStream, 0);
    for (int index = 0; index < length; index++) {
      bitOutputStream.writeByte(decodeSymbol(bitInputStream, root));
    }
  }

  private static void writeTree(
      final BitOutputStream bitOutputStream, final Node node, final int depth) {
    if (depth > MAXIMUM_TREE_DEPTH) {
      throw new IllegalArgumentException("Prefix tree is too deep.");
    }
    if (node.isLeaf()) {
      bitOutputStream.writeBit(Bit.FALSE);
      new UnsignedInteger(node.symbol, BITS_IN_A_BYTE).writeTo(bitOutputStream);
    } else {
      bitOutputStream.writeBit(Bit.TRUE);
      writeTree(bitOutputStream, node.left, depth + 1);
      writeTree(bitOutputStream, node.right, depth + 1);
    }
  }

  private static Node readTree(final BitInputStream bitInputStream, final int depth) {
    if (depth > MAXIMUM_TREE_DEPTH) {
      throw new IllegalArgumentException("Prefix tree is too deep.");
    }
    final boolean isInternal = bitInputStream.readBit().value();
    if (!isInternal) {
      final int symbol = (int) new UnsignedInteger(BITS_IN_A_BYTE).readFrom(bitInputStream).value();
      return Node.leaf(symbol, 0);
    }
    final Node left = readTree(bitInputStream, depth + 1);
    final Node right = readTree(bitInputStream, depth + 1);
    return Node.internal(left, right);
  }

  private static String[] buildCodePaths(final Node root) {
    final String[] codePaths = new String[SYMBOL_COUNT];
    buildCodePaths(root, new StringBuilder(), codePaths);
    return codePaths;
  }

  private static void buildCodePaths(
      final Node node, final StringBuilder prefix, final String[] codePaths) {
    if (node.isLeaf()) {
      if (node.symbol < 0 || node.symbol > MAXIMUM_SYMBOL_VALUE) {
        throw new IllegalArgumentException(
            String.format("Symbol out of range. Symbol: %d", node.symbol));
      }
      codePaths[node.symbol] = prefix.toString();
      return;
    }
    prefix.append('0');
    buildCodePaths(node.left, prefix, codePaths);
    prefix.setLength(prefix.length() - 1);
    prefix.append('1');
    buildCodePaths(node.right, prefix, codePaths);
    prefix.setLength(prefix.length() - 1);
  }

  private static int decodeSymbol(final BitInputStream bitInputStream, final Node root) {
    Node node = root;
    while (!node.isLeaf()) {
      node = bitInputStream.readBit().value() ? node.right : node.left;
      if (node == null) {
        throw new IllegalArgumentException("Invalid prefix code in stream.");
      }
    }
    return node.symbol;
  }
}

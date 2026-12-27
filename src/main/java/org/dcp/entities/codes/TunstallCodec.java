/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Tunstall (variable-to-fixed) codec for byte arrays.
 *
 * <p>A phrase dictionary is built by repeatedly expanding the most probable leaf phrase until the
 * leaf count reaches the fixed codeword capacity. Each dictionary phrase is assigned a fixed {@code
 * codeBits}-bit code. A trailing partial phrase is padded with byte value 0 to complete a leaf; the
 * original length stored in the header trims padding during decoding.
 */
public final class TunstallCodec implements BitStreamCodec<Integer> {

  public TunstallCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, TunstallCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, TunstallCodec::decode);
  }

  private static final int PADDING_SYMBOL = 0;

  private static final class Node {
    final int symbol;
    final Node[] children;
    final double probability;
    final long sequence;
    int codeIndex = -1;

    Node(final int symbol, final Node[] children, final double probability, final long sequence) {
      this.symbol = symbol;
      this.children = children;
      this.probability = probability;
      this.sequence = sequence;
    }

    boolean isLeaf() {
      return children == null;
    }
  }

  public static byte[] encode(final byte[] input) {
    return encode(input, 8);
  }

  public static byte[] encode(final byte[] input, final int codeBits) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    if (codeBits < 1 || codeBits > 16) {
      throw new IllegalArgumentException(
          String.format("Code width must be in range 1-16. Width: %d", codeBits));
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }

    final long[] frequencies = new long[256];
    for (final byte symbol : input) {
      frequencies[symbol & 0xFF]++;
    }
    if (frequencies[PADDING_SYMBOL] == 0) {
      frequencies[PADDING_SYMBOL] = 1;
    }
    final int[] alphabet = new int[256];
    int alphabetSize = 0;
    long totalFrequency = 0;
    for (int symbol = 0; symbol < 256; symbol++) {
      if (frequencies[symbol] > 0) {
        alphabet[alphabetSize++] = symbol;
        totalFrequency += frequencies[symbol];
      }
    }
    final int maximumLeaves = 1 << codeBits;
    if (alphabetSize > maximumLeaves) {
      throw new IllegalArgumentException(
          String.format(
              "Alphabet size %d exceeds codeword capacity %d. codeBits: %d",
              alphabetSize, maximumLeaves, codeBits));
    }
    final double[] symbolProbabilities = new double[alphabetSize];
    for (int index = 0; index < alphabetSize; index++) {
      symbolProbabilities[index] = (double) frequencies[alphabet[index]] / totalFrequency;
    }

    long[] sequenceCounter = {0};
    final Node[] rootChildren = new Node[alphabetSize];
    final PriorityQueue<Node> leafQueue =
        new PriorityQueue<>(
            (first, second) -> {
              final int probabilityCompare = Double.compare(second.probability, first.probability);
              if (probabilityCompare != 0) return probabilityCompare;
              return Long.compare(first.sequence, second.sequence);
            });
    for (int index = 0; index < alphabetSize; index++) {
      final Node leaf =
          new Node(alphabet[index], null, symbolProbabilities[index], sequenceCounter[0]++);
      rootChildren[index] = leaf;
      leafQueue.add(leaf);
    }
    final Node root = new Node(-1, rootChildren, 1.0, sequenceCounter[0]++);
    int leafCount = alphabetSize;
    while (alphabetSize > 1 && !leafQueue.isEmpty()) {
      final Node bestLeaf = leafQueue.peek();
      if (bestLeaf.probability <= 0.0) break;
      if (leafCount + (alphabetSize - 1) > maximumLeaves) break;
      leafQueue.poll();
      final Node[] newChildren = new Node[alphabetSize];
      final double baseProbability = bestLeaf.probability;
      for (int index = 0; index < alphabetSize; index++) {
        final Node child =
            new Node(
                alphabet[index],
                null,
                baseProbability * symbolProbabilities[index],
                sequenceCounter[0]++);
        newChildren[index] = child;
        leafQueue.add(child);
      }
      final Node expanded = new Node(-1, newChildren, bestLeaf.probability, bestLeaf.sequence);
      replaceChild(root, bestLeaf, expanded);
      leafCount += alphabetSize - 1;
    }

    final List<Node> leaves = new ArrayList<>();
    assignCodes(root, leaves);

    BitUtil.writeUnsignedLong(bitOutputStream, codeBits, 8);
    BitUtil.writeUnsignedLong(bitOutputStream, alphabetSize, 16);
    for (int index = 0; index < alphabetSize; index++) {
      BitUtil.writeUnsignedLong(bitOutputStream, alphabet[index], 8);
    }
    writeTree(bitOutputStream, root, 0);

    Node currentNode = root;
    for (final byte inputSymbol : input) {
      final int symbol = inputSymbol & 0xFF;
      currentNode = findChild(currentNode, symbol, alphabet, alphabetSize);
      if (currentNode == null) {
        throw new IllegalArgumentException(
            String.format("Symbol cannot be encoded by Tunstall tree. Symbol: %d", symbol));
      }
      if (currentNode.isLeaf()) {
        BitUtil.writeUnsignedLong(bitOutputStream, currentNode.codeIndex, codeBits);
        currentNode = root;
      }
    }
    if (currentNode != root) {
      while (!currentNode.isLeaf()) {
        final Node paddedChild = findChild(currentNode, PADDING_SYMBOL, alphabet, alphabetSize);
        if (paddedChild == null) {
          throw new IllegalArgumentException("Unable to pad partial Tunstall phrase.");
        }
        currentNode = paddedChild;
      }
      BitUtil.writeUnsignedLong(bitOutputStream, currentNode.codeIndex, codeBits);
    }
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    final long length = BitUtil.readUnsignedLong(bitInputStream, 32);
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    if (length == 0) {
      return new byte[0];
    }
    final int codeBits = (int) BitUtil.readUnsignedLong(bitInputStream, 8);
    if (codeBits < 1 || codeBits > 16) {
      throw new IllegalArgumentException(
          String.format("Code width out of range. Width: %d", codeBits));
    }
    final int alphabetSize = (int) BitUtil.readUnsignedLong(bitInputStream, 16);
    if (alphabetSize < 1 || alphabetSize > 256) {
      throw new IllegalArgumentException(
          String.format("Alphabet size out of range. Size: %d", alphabetSize));
    }
    final int[] alphabet = new int[alphabetSize];
    for (int index = 0; index < alphabetSize; index++) {
      alphabet[index] = (int) BitUtil.readUnsignedLong(bitInputStream, 8);
    }
    final Node root = readTree(bitInputStream, alphabetSize, 0);
    final List<byte[]> leafPhrases = new ArrayList<>();
    final int[] nextCode = {0};
    collectPhrases(root, alphabet, new ArrayList<Integer>(), leafPhrases, nextCode);
    if (nextCode[0] > (1 << codeBits)) {
      throw new IllegalArgumentException("Tunstall dictionary exceeds code capacity.");
    }

    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    long decodedCount = 0;
    while (decodedCount < length) {
      final long codeIndex = BitUtil.readUnsignedLong(bitInputStream, codeBits);
      if (codeIndex < 0 || codeIndex >= leafPhrases.size()) {
        throw new IllegalArgumentException(
            String.format("Tunstall code index out of range. Index: %d", codeIndex));
      }
      final byte[] phrase = leafPhrases.get((int) codeIndex);
      for (final byte symbol : phrase) {
        if (decodedCount >= length) break;
        output.write(symbol);
        decodedCount++;
      }
    }
    return output.toByteArray();
  }

  private static void replaceChild(final Node node, final Node oldChild, final Node newChild) {
    if (node.children == null) return;
    for (int index = 0; index < node.children.length; index++) {
      if (node.children[index] == oldChild) {
        node.children[index] = newChild;
        return;
      }
      replaceChild(node.children[index], oldChild, newChild);
    }
  }

  private static Node findChild(
      final Node node, final int symbol, final int[] alphabet, final int alphabetSize) {
    if (node == null || node.children == null) return null;
    for (int index = 0; index < alphabetSize; index++) {
      if (alphabet[index] == symbol) {
        return node.children[index];
      }
    }
    return null;
  }

  private static void assignCodes(final Node node, final List<Node> leaves) {
    if (node.isLeaf()) {
      node.codeIndex = leaves.size();
      leaves.add(node);
      return;
    }
    for (final Node child : node.children) {
      assignCodes(child, leaves);
    }
  }

  private static void writeTree(
      final BitOutputStream bitOutputStream, final Node node, final int depth) {
    if (depth > 1024) {
      throw new IllegalArgumentException("Tunstall tree is too deep.");
    }
    if (node.isLeaf()) {
      bitOutputStream.writeBit(Bit.FALSE);
      BitUtil.writeUnsignedLong(bitOutputStream, node.symbol, 8);
      return;
    }
    bitOutputStream.writeBit(Bit.TRUE);
    for (final Node child : node.children) {
      writeTree(bitOutputStream, child, depth + 1);
    }
  }

  private static Node readTree(
      final BitInputStream bitInputStream, final int alphabetSize, final int depth) {
    if (depth > 1024) {
      throw new IllegalArgumentException("Tunstall tree is too deep.");
    }
    final boolean isInternal = bitInputStream.readBit().value();
    if (!isInternal) {
      final int symbol = (int) BitUtil.readUnsignedLong(bitInputStream, 8);
      return new Node(symbol, null, 0.0, 0);
    }
    final Node[] children = new Node[alphabetSize];
    for (int index = 0; index < alphabetSize; index++) {
      children[index] = readTree(bitInputStream, alphabetSize, depth + 1);
    }
    return new Node(-1, children, 0.0, 0);
  }

  private static void collectPhrases(
      final Node node,
      final int[] alphabet,
      final List<Integer> currentPhrase,
      final List<byte[]> leafPhrases,
      final int[] nextCode) {
    if (node.isLeaf()) {
      final byte[] phrase = new byte[currentPhrase.size()];
      for (int index = 0; index < currentPhrase.size(); index++) {
        phrase[index] = (byte) (int) currentPhrase.get(index);
      }
      leafPhrases.add(phrase);
      nextCode[0]++;
      return;
    }
    for (int index = 0; index < node.children.length; index++) {
      currentPhrase.add(alphabet[index]);
      collectPhrases(node.children[index], alphabet, currentPhrase, leafPhrases, nextCode);
      currentPhrase.remove(currentPhrase.size() - 1);
    }
  }
}

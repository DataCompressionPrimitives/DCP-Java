/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.radio;

import java.util.Arrays;
import org.dcp.entities.Constants;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.Mix64Util;

/**
 * Systematic LT-style XOR fountain code with a Raptor-like systematic prefix.
 *
 * <p>Source data is split into fixed-size blocks. The first {@code blockCount} symbols are pure
 * systematic blocks; later symbols carry a pseudo-random XOR subset selected from a symbol seed by
 * a robust-soliton-inspired degree distribution. A Gaussian-elimination decoder reconstructs the
 * source from any full-rank set of symbols.
 *
 * <p>{@link Hint} and {@link StreamCodec} provide a {@link BitStreamCodec} adapter whose immutable
 * hint carries block size, original length, symbol count and seed; the stream header only carries a
 * magic marker, version and the symbol payloads.
 */
public final class XorFountainCodec {

  private static final double DEGREE_ONE_THRESHOLD = 0.20;
  private static final double DEGREE_TWO_THRESHOLD = 0.50;
  private static final double DEGREE_THREE_THRESHOLD = 0.75;
  private static final int MAXIMUM_RANDOM_DEGREE = 8;
  private static final int DEGREE_ONE = 1;
  private static final int DEGREE_TWO = 2;
  private static final int DEGREE_THREE = 3;
  private static final int DEGREE_FOUR = 4;
  private static final int SEED_MASK = 0x7FFFFFFF;
  private static final int SEED_SHIFT = 33;
  private static final long SEED_MIX_MASK = 0xFFFFFFFFL;

  public static final class Symbol {
    private final int seed;
    private final byte[] data;

    public Symbol(final int seed, final byte[] data) {
      if (data == null) throw new IllegalArgumentException("Symbol data must not be null.");
      this.seed = seed;
      this.data = data.clone();
    }

    public int seed() {
      return seed;
    }

    public byte[] data() {
      return data.clone();
    }
  }

  public static final class Decoder {
    private final int blockCount;
    private final int blockSize;
    private final boolean[] pivotPresent;
    private final boolean[][] pivotCoefficients;
    private final byte[][] pivotData;
    private int rank;

    public Decoder(final int blockCount, final int blockSize) {
      if (blockCount <= 0) {
        throw new IllegalArgumentException("Block count must be positive.");
      }
      if (blockSize <= 0) {
        throw new IllegalArgumentException("Block size must be positive.");
      }
      this.blockCount = blockCount;
      this.blockSize = blockSize;
      this.pivotPresent = new boolean[blockCount];
      this.pivotCoefficients = new boolean[blockCount][blockCount];
      this.pivotData = new byte[blockCount][blockSize];
    }

    public int blockCount() {
      return blockCount;
    }

    public int blockSize() {
      return blockSize;
    }

    public int rank() {
      return rank;
    }

    public boolean isComplete() {
      return rank == blockCount;
    }

    public boolean addSymbol(final Symbol symbol) {
      if (symbol == null) throw new IllegalArgumentException("Symbol must not be null.");
      final byte[] data = symbol.data();
      if (data.length != blockSize) {
        throw new IllegalArgumentException("Symbol size does not match block size.");
      }
      final boolean[] coefficients = subsetForSymbol(blockCount, symbol.seed());
      int column = nextSetBit(coefficients, 0);
      while (column >= 0) {
        if (!pivotPresent[column]) {
          pivotCoefficients[column] = coefficients;
          pivotData[column] = data;
          pivotPresent[column] = true;
          rank++;
          return true;
        }
        xor(coefficients, pivotCoefficients[column]);
        xor(data, pivotData[column]);
        column = nextSetBit(coefficients, column + 1);
      }
      if (!isZero(data)) {
        throw new IllegalArgumentException("Inconsistent fountain symbols.");
      }
      return false;
    }

    /**
     * Reconstructs the source blocks recoverable from the accepted symbols. Positions not yet
     * recoverable are null, allowing progressive reconstruction before full rank is reached.
     */
    public byte[][] decodePartial() {
      final byte[][] blocks = new byte[blockCount][];
      for (int column = blockCount - 1; column >= 0; column--) {
        if (!pivotPresent[column]) continue;
        final byte[] data = pivotData[column].clone();
        boolean solvable = true;
        for (int other = column + 1; other < blockCount; other++) {
          if (pivotCoefficients[column][other]) {
            if (blocks[other] == null) {
              solvable = false;
              break;
            }
            xor(data, blocks[other]);
          }
        }
        if (solvable) blocks[column] = data;
      }
      return blocks;
    }

    public byte[][] decode() {
      if (!isComplete()) {
        throw new IllegalStateException("Not enough independent fountain symbols.");
      }
      final byte[][] blocks = decodePartial();
      for (int block = 0; block < blockCount; block++) {
        if (blocks[block] == null) {
          throw new IllegalStateException("Not enough independent fountain symbols.");
        }
      }
      return blocks;
    }

    public byte[] decode(final int originalLength) {
      if (originalLength < 0 || originalLength > blockCount * blockSize) {
        throw new IllegalArgumentException("Original length is out of range.");
      }
      final byte[][] blocks = decode();
      final byte[] joined = new byte[blockCount * blockSize];
      for (int block = 0; block < blockCount; block++) {
        System.arraycopy(blocks[block], 0, joined, block * blockSize, blockSize);
      }
      return Arrays.copyOf(joined, originalLength);
    }

    private static int nextSetBit(final boolean[] coefficients, final int start) {
      for (int column = start; column < coefficients.length; column++) {
        if (coefficients[column]) return column;
      }
      return -1;
    }

    private static void xor(final boolean[] target, final boolean[] source) {
      for (int index = 0; index < target.length; index++) {
        target[index] ^= source[index];
      }
    }

    private static void xor(final byte[] target, final byte[] source) {
      for (int index = 0; index < target.length; index++) {
        target[index] ^= source[index];
      }
    }

    private static boolean isZero(final byte[] data) {
      for (final byte value : data) {
        if (value != 0) return false;
      }
      return true;
    }
  }

  /** Immutable hint for {@link StreamCodec}; parameters are validated at construction. */
  public static final class Hint {
    private final int blockSize;
    private final int originalLength;
    private final int symbolCount;
    private final long seed;
    private final int blockCount;

    public Hint(
        final int blockSize, final int originalLength, final int symbolCount, final long seed) {
      if (blockSize <= 0) throw new IllegalArgumentException("Block size must be positive.");
      if (originalLength <= 0) {
        throw new IllegalArgumentException("Original length must be positive.");
      }
      final int blocks = computeBlockCount(originalLength, blockSize);
      if (symbolCount < blocks) {
        throw new IllegalArgumentException("Need at least one symbol per source block.");
      }
      this.blockSize = blockSize;
      this.originalLength = originalLength;
      this.symbolCount = symbolCount;
      this.seed = seed;
      this.blockCount = blocks;
    }

    public int blockSize() {
      return blockSize;
    }

    public int originalLength() {
      return originalLength;
    }

    public int symbolCount() {
      return symbolCount;
    }

    public long seed() {
      return seed;
    }

    public int blockCount() {
      return blockCount;
    }
  }

  /** Streaming adapter for fountain symbols parameterized by an immutable {@link Hint}. */
  public static final class StreamCodec implements BitStreamCodec<Hint> {
    private static final byte[] MAGIC = {'D', 'C', 'P', 'F', 'O', 'U', 'N', 'T'};
    private static final int VERSION = 1;

    public StreamCodec() {}

    @Override
    public void encodeTo(
        final BitOutputStream output, final BitInputStream input, final Hint hint) {
      if (output == null || input == null || hint == null) {
        throw new IllegalArgumentException("Output, input and hint must not be null.");
      }
      final byte[] data = BitStreamCodecSupport.readBytes(input, hint.originalLength());
      final Symbol[] symbols =
          XorFountainCodec.encode(data, hint.blockSize(), hint.symbolCount(), hint.seed());
      output.writeBytes(MAGIC, 0, MAGIC.length);
      BitStreamCodecSupport.writeUnsigned(output, VERSION, Constants.BITS_IN_A_BYTE);
      for (final Symbol symbol : symbols) {
        BitStreamCodecSupport.writeUnsigned(output, symbol.seed(), Constants.BITS_IN_AN_INT);
        final byte[] payload = symbol.data();
        output.writeBytes(payload, 0, payload.length);
      }
    }

    @Override
    public void decodeFrom(
        final BitInputStream input, final BitOutputStream output, final Hint hint) {
      if (input == null || output == null || hint == null) {
        throw new IllegalArgumentException("Input, output and hint must not be null.");
      }
      final byte[] magic = new byte[MAGIC.length];
      input.readBytes(magic, 0, magic.length);
      if (!Arrays.equals(MAGIC, magic)) {
        throw new IllegalArgumentException("Invalid fountain stream magic.");
      }
      final int version = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_A_BYTE);
      if (version != VERSION) {
        throw new IllegalArgumentException("Unsupported fountain stream version: " + version);
      }
      final Decoder decoder = new Decoder(hint.blockCount(), hint.blockSize());
      for (int index = 0; index < hint.symbolCount(); index++) {
        final int seed = (int) BitStreamCodecSupport.readUnsigned(input, Constants.BITS_IN_AN_INT);
        final byte[] payload = BitStreamCodecSupport.readBytes(input, hint.blockSize());
        decoder.addSymbol(new Symbol(seed, payload));
      }
      final byte[] decoded = decoder.decode(hint.originalLength());
      output.writeBytes(decoded, 0, decoded.length);
    }
  }

  private XorFountainCodec() {}

  public static Symbol[] encode(
      final byte[] data, final int blockSize, final int symbolCount, final long seed) {
    if (data == null || data.length == 0) {
      throw new IllegalArgumentException("Data must not be null or empty.");
    }
    if (blockSize <= 0) {
      throw new IllegalArgumentException("Block size must be positive.");
    }
    final int blockCount = computeBlockCount(data.length, blockSize);
    if (symbolCount < blockCount) {
      throw new IllegalArgumentException("Need at least one symbol per source block.");
    }
    final byte[][] blocks = new byte[blockCount][blockSize];
    for (int block = 0; block < blockCount; block++) {
      final int offset = block * blockSize;
      final int length = Math.min(blockSize, data.length - offset);
      System.arraycopy(data, offset, blocks[block], 0, length);
    }
    final Symbol[] symbols = new Symbol[symbolCount];
    for (int index = 0; index < symbolCount; index++) {
      final int symbolSeed;
      if (index < blockCount) {
        symbolSeed = index;
      } else {
        symbolSeed = randomSeed(blockCount, seed, index);
      }
      final boolean[] coefficients = subsetForSymbol(blockCount, symbolSeed);
      final byte[] payload = new byte[blockSize];
      for (int block = 0; block < blockCount; block++) {
        if (coefficients[block]) {
          Decoder.xor(payload, blocks[block]);
        }
      }
      symbols[index] = new Symbol(symbolSeed, payload);
    }
    return symbols;
  }

  public static boolean[] subsetForSymbol(final int blockCount, final int symbolSeed) {
    if (blockCount <= 0) throw new IllegalArgumentException("Block count must be positive.");
    if (symbolSeed >= 0 && symbolSeed < blockCount) {
      final boolean[] systematic = new boolean[blockCount];
      systematic[symbolSeed] = true;
      return systematic;
    }
    long state = Mix64Util.mix((symbolSeed & SEED_MIX_MASK) ^ Mix64Util.GAMMA);
    final int[] indices = new int[blockCount];
    for (int index = 0; index < blockCount; index++) indices[index] = index;
    int degree;
    final double selector = Mix64Util.unitDouble(state);
    state = Mix64Util.mix(state + 1);
    if (selector < DEGREE_ONE_THRESHOLD) {
      degree = DEGREE_ONE;
    } else if (selector < DEGREE_TWO_THRESHOLD) {
      degree = DEGREE_TWO;
    } else if (selector < DEGREE_THREE_THRESHOLD) {
      degree = DEGREE_THREE;
    } else {
      final int maximum = Math.min(blockCount, MAXIMUM_RANDOM_DEGREE);
      degree =
          DEGREE_FOUR
              + (maximum > DEGREE_FOUR ? Mix64Util.boundedInt(state, maximum - DEGREE_THREE) : 0);
    }
    degree = Math.max(DEGREE_ONE, Math.min(degree, blockCount));
    for (int selected = 0; selected < degree; selected++) {
      final int remaining = blockCount - selected;
      final int swap =
          selected + Mix64Util.boundedInt(Mix64Util.mix(state + selected + 1), remaining);
      final int temporary = indices[selected];
      indices[selected] = indices[swap];
      indices[swap] = temporary;
    }
    final boolean[] result = new boolean[blockCount];
    for (int selected = 0; selected < degree; selected++) {
      result[indices[selected]] = true;
    }
    return result;
  }

  private static int computeBlockCount(final int originalLength, final int blockSize) {
    return (int) (((long) originalLength + blockSize - 1L) / blockSize);
  }

  private static int randomSeed(final int blockCount, final long seed, final int index) {
    long mixed = Mix64Util.mix(seed + (long) index * Mix64Util.GAMMA);
    int candidate = (int) ((mixed >>> SEED_SHIFT) & SEED_MASK);
    final int range = Integer.MAX_VALUE - blockCount;
    if (range <= 0) return Math.max(blockCount, candidate);
    candidate = blockCount + (int) (Integer.toUnsignedLong(candidate) % range);
    return candidate;
  }
}

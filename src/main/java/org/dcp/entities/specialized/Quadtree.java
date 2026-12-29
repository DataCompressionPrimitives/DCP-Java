/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Generic square quadtree partitioner for image/video block layouts. */
public final class Quadtree {

  public static final class Block {
    public final int x;
    public final int y;
    public final int size;

    public Block(final int x, final int y, final int size) {
      this.x = x;
      this.y = y;
      this.size = size;
    }
  }

  private Quadtree() {}

  public static List<Block> partition(
      final int width,
      final int height,
      final int minimumBlockSize,
      final int maximumBlockSize,
      final Predicate<Block> splitPredicate) {
    if (width <= 0 || height <= 0 || minimumBlockSize < 1 || maximumBlockSize < minimumBlockSize) {
      throw new IllegalArgumentException("Invalid quadtree dimensions.");
    }
    if (!isPowerOfTwo(minimumBlockSize) || !isPowerOfTwo(maximumBlockSize)) {
      throw new IllegalArgumentException("Quadtree block sizes must be powers of two.");
    }
    if (width % maximumBlockSize != 0
        || height % maximumBlockSize != 0
        || maximumBlockSize % minimumBlockSize != 0) {
      throw new IllegalArgumentException("Quadtree image dimensions must align to block sizes.");
    }
    if (splitPredicate == null) {
      throw new IllegalArgumentException("Split predicate must not be null.");
    }
    final List<Block> blocks = new ArrayList<>();
    for (int y = 0; y < height; y += maximumBlockSize) {
      for (int x = 0; x < width; x += maximumBlockSize) {
        split(new Block(x, y, maximumBlockSize), minimumBlockSize, splitPredicate, blocks);
      }
    }
    return blocks;
  }

  private static void split(
      final Block block,
      final int minimumBlockSize,
      final Predicate<Block> splitPredicate,
      final List<Block> blocks) {
    if (block.size > minimumBlockSize && splitPredicate.test(block)) {
      final int half = block.size / 2;
      split(new Block(block.x, block.y, half), minimumBlockSize, splitPredicate, blocks);
      split(new Block(block.x + half, block.y, half), minimumBlockSize, splitPredicate, blocks);
      split(new Block(block.x, block.y + half, half), minimumBlockSize, splitPredicate, blocks);
      split(
          new Block(block.x + half, block.y + half, half),
          minimumBlockSize,
          splitPredicate,
          blocks);
    } else {
      blocks.add(block);
    }
  }

  private static boolean isPowerOfTwo(final int value) {
    return value > 0 && (value & (value - 1)) == 0;
  }
}

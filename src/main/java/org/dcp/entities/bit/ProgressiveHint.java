/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.bit;

/**
 * Immutable hint for progressive decoders: logical unit count plus optional bit and quality-layer
 * cutoffs.
 *
 * <p>Absent limits are represented by {@link #UNBOUNDED_BITS} and {@link #UNBOUNDED_QUALITY_LAYER};
 * use {@link #hasMaxBitsToRead()} and {@link #hasMaxQualityLayer()} before applying a limit.
 * Instances are immutable and thread-safe.
 */
public final class ProgressiveHint {

  public static final long UNBOUNDED_BITS = -1L;
  public static final int UNBOUNDED_QUALITY_LAYER = -1;

  private final long logicalUnitCount;
  private final long maxBitsToRead;
  private final int maxQualityLayer;

  public ProgressiveHint(final long logicalUnitCount) {
    this(logicalUnitCount, null, null);
  }

  public ProgressiveHint(
      final long logicalUnitCount, final Long maxBitsToRead, final Integer maxQualityLayer) {
    if (logicalUnitCount < 0) {
      throw new IllegalArgumentException(
          String.format("Logical unit count must be non-negative: %d", logicalUnitCount));
    }
    if (maxBitsToRead != null && maxBitsToRead < 0) {
      throw new IllegalArgumentException(
          String.format("Max bits to read must be non-negative: %d", maxBitsToRead));
    }
    if (maxQualityLayer != null && maxQualityLayer < 0) {
      throw new IllegalArgumentException(
          String.format("Max quality layer must be non-negative: %d", maxQualityLayer));
    }
    this.logicalUnitCount = logicalUnitCount;
    this.maxBitsToRead = maxBitsToRead == null ? UNBOUNDED_BITS : maxBitsToRead.longValue();
    this.maxQualityLayer =
        maxQualityLayer == null ? UNBOUNDED_QUALITY_LAYER : maxQualityLayer.intValue();
  }

  public long logicalUnitCount() {
    return logicalUnitCount;
  }

  public long maxBitsToRead() {
    return maxBitsToRead;
  }

  public int maxQualityLayer() {
    return maxQualityLayer;
  }

  public boolean hasMaxBitsToRead() {
    return maxBitsToRead >= 0L;
  }

  public boolean hasMaxQualityLayer() {
    return maxQualityLayer >= 0;
  }

  public boolean allowsQualityLayer(final int qualityLayer) {
    if (qualityLayer < 0) {
      throw new IllegalArgumentException(
          String.format("Quality layer must be non-negative: %d", qualityLayer));
    }
    return !hasMaxQualityLayer() || qualityLayer <= maxQualityLayer;
  }

  public boolean bitLimitReached(final long bitsRead) {
    if (bitsRead < 0) {
      throw new IllegalArgumentException(
          String.format("Bits read must be non-negative: %d", bitsRead));
    }
    return hasMaxBitsToRead() && bitsRead >= maxBitsToRead;
  }

  public long remainingBits(final long bitsRead) {
    if (bitsRead < 0) {
      throw new IllegalArgumentException(
          String.format("Bits read must be non-negative: %d", bitsRead));
    }
    if (!hasMaxBitsToRead()) {
      return UNBOUNDED_BITS;
    }
    return Math.max(0L, maxBitsToRead - bitsRead);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (!(other instanceof ProgressiveHint)) return false;
    final ProgressiveHint that = (ProgressiveHint) other;
    return logicalUnitCount == that.logicalUnitCount
        && maxBitsToRead == that.maxBitsToRead
        && maxQualityLayer == that.maxQualityLayer;
  }

  @Override
  public int hashCode() {
    int result = Long.hashCode(logicalUnitCount);
    result = 31 * result + Long.hashCode(maxBitsToRead);
    result = 31 * result + maxQualityLayer;
    return result;
  }

  @Override
  public String toString() {
    return String.format(
        "ProgressiveHint{logicalUnitCount=%d, maxBitsToRead=%d, maxQualityLayer=%d}",
        logicalUnitCount, maxBitsToRead, maxQualityLayer);
  }
}

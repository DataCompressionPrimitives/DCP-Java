/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import java.util.Arrays;
import java.util.Comparator;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.graphics.Morton3D;
import org.dcp.entities.primitives.Base128Varint;
import org.dcp.entities.specialized.EventCameraQuadtree;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Sparse event-camera temporal stream with Morton ordering and quadtree timestamp deltas.
 *
 * <p>A synthetic sensor stream is generated as a few spatial event clusters moving over time. The
 * stream is Morton-ordered in {@code (x, y, quantized-time)} space, showing much better prefix
 * spatial coherence than temporal order, then quadtree-grouped with per-block timestamp deltas and
 * serialized with base-128 varints.
 */
public final class EventCameraMortonExample {

  private static final int WIDTH = 64;
  private static final int HEIGHT = 64;
  private static final int EVENT_COUNT = 512;
  private static final int PREFIX_EVENTS = 64;
  private static final int MINIMUM_BLOCK = 4;
  private static final int MAXIMUM_BLOCK = 32;
  private static final int TIME_RESOLUTION_BITS = 10;
  private static final int RAW_BYTES_PER_EVENT = Integer.BYTES * 2 + Long.BYTES + 1;
  private static final int EVENT_CLUSTERS = 4;
  private static final int CLUSTER_SPACING = 12;
  private static final int CLUSTER_JITTER = 3;
  private static final int TIME_STEP = 4;

  public static final class Result {
    public final int eventCount;
    public final int blockCount;
    public final double temporalPrefixDistance;
    public final double mortonPrefixDistance;
    public final int rawBytes;
    public final int encodedBytes;
    public final boolean roundTrip;

    Result(
        final int eventCount,
        final int blockCount,
        final double temporalPrefixDistance,
        final double mortonPrefixDistance,
        final int rawBytes,
        final int encodedBytes,
        final boolean roundTrip) {
      this.eventCount = eventCount;
      this.blockCount = blockCount;
      this.temporalPrefixDistance = temporalPrefixDistance;
      this.mortonPrefixDistance = mortonPrefixDistance;
      this.rawBytes = rawBytes;
      this.encodedBytes = encodedBytes;
      this.roundTrip = roundTrip;
    }
  }

  private EventCameraMortonExample() {}

  public static Result run() {
    final EventCameraQuadtree.Event[] events = generateEvents();
    final EventCameraQuadtree.Event[] temporal = events.clone();
    Arrays.sort(
        temporal, Comparator.comparingLong((EventCameraQuadtree.Event event) -> event.timestamp));
    final double temporalPrefixDistance = averagePrefixDistance(temporal);
    final EventCameraQuadtree.Event[] morton = mortonOrder(events);
    final double mortonPrefixDistance = averagePrefixDistance(morton);
    final EventCameraQuadtree.Result encoded =
        EventCameraQuadtree.encode(morton, WIDTH, HEIGHT, MINIMUM_BLOCK, MAXIMUM_BLOCK);
    final EventCameraQuadtree.Event[] decoded = EventCameraQuadtree.decode(encoded);
    final boolean roundTrip = sameEventMultiset(events, decoded);
    final int encodedBytes = estimateSerializedBytes(encoded);
    return new Result(
        events.length,
        encoded.blockCount(),
        temporalPrefixDistance,
        mortonPrefixDistance,
        events.length * RAW_BYTES_PER_EVENT,
        encodedBytes,
        roundTrip);
  }

  private static EventCameraQuadtree.Event[] generateEvents() {
    final EventCameraQuadtree.Event[] events = new EventCameraQuadtree.Event[EVENT_COUNT];
    for (int index = 0; index < events.length; index++) {
      final int cluster = index % EVENT_CLUSTERS;
      final int drift = index / 32;
      final int centerX = (CLUSTER_SPACING + cluster * CLUSTER_SPACING + drift) % WIDTH;
      final int centerY = (18 + ((cluster * 11) % 24) + drift / 2) % HEIGHT;
      final int jitter = CLUSTER_JITTER * 2 + 1;
      final int x = clamp(centerX + ((index * 7) % jitter) - CLUSTER_JITTER, 0, WIDTH - 1);
      final int y = clamp(centerY + ((index * 11) % jitter) - CLUSTER_JITTER, 0, HEIGHT - 1);
      final long timestamp = index * (long) TIME_STEP + ((index * 13L) % 5L);
      events[index] = new EventCameraQuadtree.Event(x, y, timestamp, (index & 1) == 0);
    }
    return events;
  }

  private static EventCameraQuadtree.Event[] mortonOrder(final EventCameraQuadtree.Event[] events) {
    long maximumTimestamp = 0L;
    for (final EventCameraQuadtree.Event event : events) {
      maximumTimestamp = Math.max(maximumTimestamp, event.timestamp);
    }
    final int[] x = new int[events.length];
    final int[] y = new int[events.length];
    final int[] time = new int[events.length];
    final int timeMaximum = (1 << TIME_RESOLUTION_BITS) - 1;
    for (int index = 0; index < events.length; index++) {
      x[index] = events[index].x;
      y[index] = events[index].y;
      time[index] =
          maximumTimestamp == 0L
              ? 0
              : (int) Math.round((double) events[index].timestamp / maximumTimestamp * timeMaximum);
    }
    final int[] order = Morton3D.sortOrder(x, y, time);
    final EventCameraQuadtree.Event[] sorted = new EventCameraQuadtree.Event[events.length];
    for (int index = 0; index < order.length; index++) sorted[index] = events[order[index]];
    return sorted;
  }

  private static double averagePrefixDistance(final EventCameraQuadtree.Event[] events) {
    final int limit = Math.min(PREFIX_EVENTS, events.length);
    if (limit < 2) return 0.0;
    double total = 0.0;
    for (int index = 1; index < limit; index++) {
      total +=
          Math.abs(events[index].x - events[index - 1].x)
              + Math.abs(events[index].y - events[index - 1].y);
    }
    return total / (limit - 1);
  }

  private static boolean sameEventMultiset(
      final EventCameraQuadtree.Event[] expected, final EventCameraQuadtree.Event[] actual) {
    if (expected.length != actual.length) return false;
    final EventCameraQuadtree.Event[] left = sortedCopy(expected);
    final EventCameraQuadtree.Event[] right = sortedCopy(actual);
    for (int index = 0; index < left.length; index++) {
      if (left[index].x != right[index].x
          || left[index].y != right[index].y
          || left[index].timestamp != right[index].timestamp
          || left[index].polarity != right[index].polarity) {
        return false;
      }
    }
    return true;
  }

  private static EventCameraQuadtree.Event[] sortedCopy(final EventCameraQuadtree.Event[] events) {
    final EventCameraQuadtree.Event[] copy = events.clone();
    Arrays.sort(
        copy,
        Comparator.comparingLong((EventCameraQuadtree.Event event) -> event.timestamp)
            .thenComparingInt(event -> event.x)
            .thenComparingInt(event -> event.y));
    return copy;
  }

  private static int estimateSerializedBytes(final EventCameraQuadtree.Result result) {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      Base128Varint.writeUnsigned(output, result.width());
      Base128Varint.writeUnsigned(output, result.height());
      Base128Varint.writeUnsigned(output, result.minimumBlockSize());
      Base128Varint.writeUnsigned(output, result.maximumBlockSize());
      Base128Varint.writeUnsigned(output, result.blockCount());
      Base128Varint.writeUnsigned(output, result.eventCount());
      final int[] blockX = result.blockX();
      final int[] blockY = result.blockY();
      final int[] blockSize = result.blockSize();
      final int[] counts = result.blockEventCounts();
      final long[] firstTimestamps = result.blockFirstTimestamp();
      for (int block = 0; block < result.blockCount(); block++) {
        Base128Varint.writeUnsigned(output, blockX[block]);
        Base128Varint.writeUnsigned(output, blockY[block]);
        Base128Varint.writeUnsigned(output, blockSize[block]);
        Base128Varint.writeUnsigned(output, counts[block]);
        Base128Varint.writeUnsigned(output, firstTimestamps[block]);
      }
      final int[] eventX = result.eventX();
      final int[] eventY = result.eventY();
      final long[] deltas = result.timestampDeltas();
      final boolean[] polarities = result.polarity();
      for (int index = 0; index < result.eventCount(); index++) {
        Base128Varint.writeUnsigned(output, eventX[index]);
        Base128Varint.writeUnsigned(output, eventY[index]);
        Base128Varint.writeUnsigned(output, deltas[index]);
        output.writeBit(polarities[index] ? Bit.TRUE : Bit.FALSE);
      }
      output.flushBits();
      return output.toByteArray().length;
    }
  }

  private static int clamp(final int value, final int minimum, final int maximum) {
    return Math.max(minimum, Math.min(maximum, value));
  }

  public static void main(final String[] args) {
    final Result result = run();
    System.out.printf(
        "Event camera Morton: events=%d blocks=%d prefixDist temporal=%.2f morton=%.2f "
            + "raw=%d bytes encoded=%d exact=%s%n",
        result.eventCount,
        result.blockCount,
        result.temporalPrefixDistance,
        result.mortonPrefixDistance,
        result.rawBytes,
        result.encodedBytes,
        result.roundTrip);
  }
}

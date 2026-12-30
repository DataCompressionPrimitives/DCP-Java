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
import java.util.Comparator;
import java.util.List;

/**
 * Event-camera quadtree grouping with per-block timestamp-delta compression.
 *
 * <p>Events are assigned to power-of-two quadtree leaves chosen by an event-presence predicate.
 * Within each leaf events are ordered by timestamp and encoded as one absolute first timestamp
 * followed by deltas. Results are immutable copies; decoding restores the block-grouped events.
 */
public final class EventCameraQuadtree {

  /** Immutable event-camera sample. */
  public static final class Event {
    public final int x;
    public final int y;
    public final long timestamp;
    public final boolean polarity;

    public Event(final int x, final int y, final long timestamp, final boolean polarity) {
      this.x = x;
      this.y = y;
      this.timestamp = timestamp;
      this.polarity = polarity;
    }
  }

  /** Immutable quadtree-grouped event stream. */
  public static final class Result {
    private final int width;
    private final int height;
    private final int minimumBlockSize;
    private final int maximumBlockSize;
    private final int[] blockX;
    private final int[] blockY;
    private final int[] blockSize;
    private final int[] blockEventCounts;
    private final long[] blockFirstTimestamp;
    private final int[] eventX;
    private final int[] eventY;
    private final long[] timestampDeltas;
    private final boolean[] polarity;

    private Result(
        final int width,
        final int height,
        final int minimumBlockSize,
        final int maximumBlockSize,
        final int[] blockX,
        final int[] blockY,
        final int[] blockSize,
        final int[] blockEventCounts,
        final long[] blockFirstTimestamp,
        final int[] eventX,
        final int[] eventY,
        final long[] timestampDeltas,
        final boolean[] polarity) {
      this.width = width;
      this.height = height;
      this.minimumBlockSize = minimumBlockSize;
      this.maximumBlockSize = maximumBlockSize;
      this.blockX = blockX.clone();
      this.blockY = blockY.clone();
      this.blockSize = blockSize.clone();
      this.blockEventCounts = blockEventCounts.clone();
      this.blockFirstTimestamp = blockFirstTimestamp.clone();
      this.eventX = eventX.clone();
      this.eventY = eventY.clone();
      this.timestampDeltas = timestampDeltas.clone();
      this.polarity = polarity.clone();
    }

    public int width() {
      return width;
    }

    public int height() {
      return height;
    }

    public int minimumBlockSize() {
      return minimumBlockSize;
    }

    public int maximumBlockSize() {
      return maximumBlockSize;
    }

    public int blockCount() {
      return blockX.length;
    }

    public int eventCount() {
      return eventX.length;
    }

    public int[] blockX() {
      return blockX.clone();
    }

    public int[] blockY() {
      return blockY.clone();
    }

    public int[] blockSize() {
      return blockSize.clone();
    }

    public int[] blockEventCounts() {
      return blockEventCounts.clone();
    }

    public long[] blockFirstTimestamp() {
      return blockFirstTimestamp.clone();
    }

    public int[] eventX() {
      return eventX.clone();
    }

    public int[] eventY() {
      return eventY.clone();
    }

    public long[] timestampDeltas() {
      return timestampDeltas.clone();
    }

    public boolean[] polarity() {
      return polarity.clone();
    }
  }

  private EventCameraQuadtree() {}

  public static Result encode(
      final Event[] events,
      final int width,
      final int height,
      final int minimumBlockSize,
      final int maximumBlockSize) {
    if (events == null) throw new IllegalArgumentException("Events must not be null.");
    for (final Event event : events) {
      if (event == null) throw new IllegalArgumentException("Event must not be null.");
      if (event.x < 0 || event.x >= width || event.y < 0 || event.y >= height) {
        throw new IllegalArgumentException("Event coordinates are outside the sensor.");
      }
    }
    final List<Quadtree.Block> blocks =
        Quadtree.partition(
            width,
            height,
            minimumBlockSize,
            maximumBlockSize,
            block -> containsEvent(events, block));
    final List<List<Event>> assigned = new ArrayList<>(blocks.size());
    for (int index = 0; index < blocks.size(); index++) assigned.add(new ArrayList<Event>());
    for (final Event event : events) {
      final int blockIndex = findBlock(blocks, event.x, event.y);
      if (blockIndex < 0) {
        throw new IllegalArgumentException("No quadtree block contains an event.");
      }
      assigned.get(blockIndex).add(event);
    }
    final int[] blockX = new int[blocks.size()];
    final int[] blockY = new int[blocks.size()];
    final int[] blockSize = new int[blocks.size()];
    final int[] counts = new int[blocks.size()];
    final long[] firstTimestamps = new long[blocks.size()];
    final int[] eventX = new int[events.length];
    final int[] eventY = new int[events.length];
    final long[] deltas = new long[events.length];
    final boolean[] polarities = new boolean[events.length];
    int write = 0;
    for (int block = 0; block < blocks.size(); block++) {
      final Quadtree.Block definition = blocks.get(block);
      blockX[block] = definition.x;
      blockY[block] = definition.y;
      blockSize[block] = definition.size;
      final List<Event> blockEvents = assigned.get(block);
      blockEvents.sort(Comparator.comparingLong(event -> event.timestamp));
      counts[block] = blockEvents.size();
      if (blockEvents.isEmpty()) continue;
      firstTimestamps[block] = blockEvents.get(0).timestamp;
      long previous = 0L;
      for (int index = 0; index < blockEvents.size(); index++) {
        final Event event = blockEvents.get(index);
        eventX[write] = event.x;
        eventY[write] = event.y;
        deltas[write] = event.timestamp - previous;
        polarities[write] = event.polarity;
        previous = event.timestamp;
        write++;
      }
    }
    return new Result(
        width,
        height,
        minimumBlockSize,
        maximumBlockSize,
        blockX,
        blockY,
        blockSize,
        counts,
        firstTimestamps,
        eventX,
        eventY,
        deltas,
        polarities);
  }

  public static Event[] decode(final Result result) {
    if (result == null) throw new IllegalArgumentException("Result must not be null.");
    final Event[] events = new Event[result.eventCount()];
    int read = 0;
    for (int block = 0; block < result.blockCount(); block++) {
      long timestamp = 0L;
      for (int index = 0; index < result.blockEventCounts[block]; index++) {
        timestamp += result.timestampDeltas[read];
        events[read] =
            new Event(result.eventX[read], result.eventY[read], timestamp, result.polarity[read]);
        read++;
      }
    }
    return events;
  }

  private static boolean containsEvent(final Event[] events, final Quadtree.Block block) {
    for (final Event event : events) {
      if (event.x >= block.x
          && event.x < block.x + block.size
          && event.y >= block.y
          && event.y < block.y + block.size) {
        return true;
      }
    }
    return false;
  }

  private static int findBlock(final List<Quadtree.Block> blocks, final int x, final int y) {
    for (int index = 0; index < blocks.size(); index++) {
      final Quadtree.Block block = blocks.get(index);
      if (x >= block.x && x < block.x + block.size && y >= block.y && y < block.y + block.size) {
        return index;
      }
    }
    return -1;
  }
}

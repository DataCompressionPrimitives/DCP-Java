/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.specialized;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.specialized.EventCameraQuadtree;
import org.junit.Test;

public class EventCameraQuadtreeTest {

  @Test
  public void testQuadtreeGroupingAndTimestampDeltas() {
    final EventCameraQuadtree.Event[] events = {
      new EventCameraQuadtree.Event(7, 7, 100L, true),
      new EventCameraQuadtree.Event(1, 2, 50L, false),
      new EventCameraQuadtree.Event(2, 3, 75L, true),
      new EventCameraQuadtree.Event(7, 6, 40L, false)
    };
    final EventCameraQuadtree.Result result = EventCameraQuadtree.encode(events, 8, 8, 2, 4);
    assertEquals(8, result.width());
    assertEquals(8, result.height());
    assertEquals(2, result.minimumBlockSize());
    assertEquals(4, result.maximumBlockSize());
    assertEquals(events.length, result.eventCount());
    assertTrue(result.blockCount() > 0);
    final EventCameraQuadtree.Event[] decoded = EventCameraQuadtree.decode(result);
    assertEquals(events.length, decoded.length);
    for (final EventCameraQuadtree.Event event : events) {
      boolean found = false;
      for (final EventCameraQuadtree.Event candidate : decoded) {
        if (candidate.x == event.x
            && candidate.y == event.y
            && candidate.timestamp == event.timestamp
            && candidate.polarity == event.polarity) {
          found = true;
          break;
        }
      }
      assertTrue("Missing decoded event", found);
    }
    int block = 0;
    int read = 0;
    while (block < result.blockCount()) {
      final int count = result.blockEventCounts()[block];
      if (count == 0) {
        block++;
        continue;
      }
      long timestamp = 0L;
      for (int entry = 0; entry < count; entry++) {
        timestamp += result.timestampDeltas()[read];
        assertEquals(timestamp, decoded[read].timestamp);
        read++;
      }
      block++;
    }
  }

  @Test
  public void testEmptyResultAndValidation() {
    final EventCameraQuadtree.Event[] none = new EventCameraQuadtree.Event[0];
    final EventCameraQuadtree.Result empty = EventCameraQuadtree.encode(none, 8, 8, 2, 4);
    assertEquals(0, empty.eventCount());
    assertEquals(0, EventCameraQuadtree.decode(empty).length);
    final EventCameraQuadtree.Event[] invalid = {new EventCameraQuadtree.Event(9, 0, 1L, true)};
    expectIllegal(() -> EventCameraQuadtree.encode(null, 8, 8, 2, 4));
    expectIllegal(() -> EventCameraQuadtree.encode(invalid, 8, 8, 2, 4));
    expectIllegal(
        () -> EventCameraQuadtree.encode(new EventCameraQuadtree.Event[] {null}, 8, 8, 2, 4));
    expectIllegal(() -> EventCameraQuadtree.encode(none, 8, 8, 3, 6));
    expectIllegal(() -> EventCameraQuadtree.decode(null));
    final int[] blockX = empty.blockX();
    if (blockX.length > 0) {
      final int original = empty.blockX()[0];
      blockX[0] = 99;
      assertEquals(original, empty.blockX()[0]);
    }
  }
}

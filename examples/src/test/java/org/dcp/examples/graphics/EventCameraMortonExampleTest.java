/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EventCameraMortonExampleTest {

  @Test
  public void testSparseEventsMortonCoherenceAndQuadtreeRoundTrip() {
    final EventCameraMortonExample.Result result = EventCameraMortonExample.run();
    assertTrue(result.eventCount == 512);
    assertTrue(result.blockCount > 0);
    assertTrue(
        "Morton order should improve prefix spatial coherence",
        result.mortonPrefixDistance < result.temporalPrefixDistance);
    assertTrue(result.encodedBytes < result.rawBytes);
    assertTrue(result.roundTrip);
  }
}

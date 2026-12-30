/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TeapotGraphCompressionExampleTest {

  @Test
  public void testComposableMortonCsrGraphCompression() throws Exception {
    final TeapotGraphCompressionExample.Result result = TeapotGraphCompressionExample.run();
    assertTrue(result.vertexCount > 100);
    assertTrue(result.triangleCount > 100);
    assertTrue(result.undirectedEdgeCount > 100);
    assertTrue(result.roundTrip);
    assertTrue("Expected graph compression", result.compressedBytes < result.rawBytes);
    expectIllegal(() -> TeapotGraphCompressionExample.encode(null, 0));
    expectIllegal(() -> TeapotGraphCompressionExample.decode(null));
    expectIllegal(() -> TeapotGraphCompressionExample.decode(new byte[4]));
    expectIllegal(() -> TeapotGraphCompressionExample.decode(new byte[20]));
  }
}

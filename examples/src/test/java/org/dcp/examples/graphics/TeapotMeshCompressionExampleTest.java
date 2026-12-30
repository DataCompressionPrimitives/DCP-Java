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

public class TeapotMeshCompressionExampleTest {

  @Test
  public void testRealTeapotMeshRoundTrip() throws Exception {
    final TeapotMeshCompressionExample.Statistics statistics = TeapotMeshCompressionExample.run();
    assertTrue(statistics.vertexCount > 100);
    assertTrue(statistics.faceCount > 100);
    assertTrue(statistics.roundTrip);
    assertTrue(statistics.compressedBytes < statistics.rawBytes);
  }
}

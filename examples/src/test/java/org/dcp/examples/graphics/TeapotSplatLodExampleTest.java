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

public class TeapotSplatLodExampleTest {

  @Test
  public void testRealTeapotSplatLodAndAtlas() throws Exception {
    final TeapotSplatLodExample.Result result = TeapotSplatLodExample.run();
    assertTrue(result.splatCount > 100);
    assertTrue(result.clusterCount > 0);
    assertTrue(result.atlasWidth > 0 && result.atlasHeight > 0);
    assertTrue(result.residualsExact);
    assertTrue(
        "Wavelet reconstruction error too high: " + result.waveletError,
        result.waveletError < 1.0e-3);
  }
}

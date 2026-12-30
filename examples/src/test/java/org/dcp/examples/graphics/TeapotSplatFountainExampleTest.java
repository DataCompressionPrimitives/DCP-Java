/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.graphics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TeapotSplatFountainExampleTest {

  @Test
  public void testProgressiveSplatReconstructionWithFountainSymbols() throws Exception {
    final TeapotSplatFountainExample.Result result = TeapotSplatFountainExample.run();
    assertEquals(result.clusterCount, result.afterParents.pointCount);
    assertEquals(0, result.afterParents.refinedClusters);
    assertTrue(result.afterTwoResiduals.pointCount > result.afterParents.pointCount);
    assertEquals(2, result.afterTwoResiduals.refinedClusters);
    assertEquals(result.splatCount, result.fullRecovery.pointCount);
    assertEquals(0.0, result.fullRecovery.maxAbsError, 0.0);
    assertTrue(result.fullRoundTrip);
  }
}

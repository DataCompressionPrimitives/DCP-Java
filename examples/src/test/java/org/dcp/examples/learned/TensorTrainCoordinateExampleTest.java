/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.learned;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TensorTrainCoordinateExampleTest {

  @Test
  public void testQuantizedTensorTrainCoordinateQueries() {
    final TensorTrainCoordinateExample.Result result = TensorTrainCoordinateExample.run();
    assertTrue(result.gridSize == 16);
    assertTrue(result.parameterCount == 96);
    assertTrue(result.packedBytes > 0);
    assertTrue(result.packRoundTrip);
    assertTrue(
        "Expected useful INT4 coordinate approximation: " + result.maxAbsError,
        result.maxAbsError < 0.5);
    assertTrue(
        "Core query should agree with dense contraction: " + result.coreVersusDenseError,
        result.coreVersusDenseError < 1.0e-9);
  }
}

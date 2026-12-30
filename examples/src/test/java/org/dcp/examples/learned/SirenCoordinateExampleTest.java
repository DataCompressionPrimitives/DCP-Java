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

public class SirenCoordinateExampleTest {

  @Test
  public void testSirenTrainingImprovesLoss() {
    final SirenCoordinateExample.Model model = SirenCoordinateExample.train();
    assertTrue("Expected training to reduce loss", model.finalLoss() < model.initialLoss());
    assertTrue("Expected finite evaluation", Double.isFinite(model.evaluate(0.25)));
    assertTrue("Expected compact byte-quantized parameters", model.parameterCount() == 48);
  }
}

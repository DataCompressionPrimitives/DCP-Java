/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NextGenVideoExampleTest {

  @Test
  public void testVideoPipelineCombinesMp4VvcLatentsAndGrain() {
    final NextGenVideoExample.Result result = NextGenVideoExample.run();
    assertTrue(result.frameCount == 8);
    assertTrue(result.mp4Exact);
    assertTrue(result.mp4Bytes > 0);
    assertTrue(result.latentValues == 32 * 32);
    assertTrue(result.latentMaxError >= 0);
    assertTrue(result.grainSamples == 32 * 32);
    assertTrue("Expected usable VVC PSNR: " + result.vvcPsnr, result.vvcPsnr > 18.0);
  }
}

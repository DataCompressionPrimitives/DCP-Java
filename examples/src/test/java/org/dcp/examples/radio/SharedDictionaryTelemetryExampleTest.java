/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.radio;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SharedDictionaryTelemetryExampleTest {

  @Test
  public void testIncrementalTelemetryFramesShareOneDictionary() {
    final SharedDictionaryTelemetryExample.Result result = SharedDictionaryTelemetryExample.run();
    assertTrue(result.frameCount == 4);
    assertTrue(result.dictionaryBytes == 4096);
    assertTrue(result.roundTrip);
    assertTrue(result.encodedFrameBytes > 0);
    assertTrue(result.fullFrameEncodedBytes > result.encodedFrameBytes);
  }
}

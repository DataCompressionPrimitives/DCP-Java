/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class Mp3AudioTest {

  @Test
  public void testMp3StyleAudioEncodingRoundTrip() {
    final short[] original = Mp3AudioExample.sampleAudio(8000, 576 * 4);
    final byte[] encoded = Mp3AudioExample.encode(original);
    final short[] decoded = Mp3AudioExample.decode(encoded);
    assertEquals(original.length, decoded.length);
    final double snr = Mp3AudioExample.snr(original, decoded);
    assertTrue("Audio SNR too low: " + snr, snr > 20.0);
    assertTrue("Expected compression over raw PCM", encoded.length < original.length * 2);
  }
}

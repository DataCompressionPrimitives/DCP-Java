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

public class NextGenRadioAudioExampleTest {

  @Test
  public void testAudioRadioShowcase() {
    final NextGenRadioAudioExample.Result result = NextGenRadioAudioExample.run();
    assertTrue(result.rvqStages == 4);
    assertTrue(result.rvqRelativeError >= 0.0 && result.rvqRelativeError < 0.5);
    assertTrue(result.aprsDecoded == 39123456L);
    assertTrue(result.ft8Valid);
    assertTrue(result.ft8CorruptRejected);
    assertTrue(result.semanticScales == 2);
    assertTrue(result.semanticRelativeError < 0.5);
    assertTrue(result.semanticFrameRoundTrip);
    assertTrue(result.semanticLayerErrors.length == result.semanticScales + 1);
    assertTrue(
        "Expected semantic-only layer to be coarser",
        result.semanticLayerErrors[0] > result.semanticLayerErrors[result.semanticScales]);
    assertTrue(result.semanticLayerErrors[result.semanticScales] == result.semanticRelativeError);
    assertTrue(
        "Expected prefix read to leave later scales unread", result.semanticPrefixUnreadBytes > 0);
    assertTrue(result.vocoderSinusoids > 0);
    assertTrue("Vocoder SNR too low: " + result.vocoderSnr, result.vocoderSnr > 10.0);
    assertTrue(
        "Coded vocoder SNR too low: " + result.vocoderCodedSnr, result.vocoderCodedSnr > 8.0);
    assertTrue(result.ldpcValid);
    assertTrue(result.ldpcCorruptRejected);
    assertTrue(result.fountainBlocks == 10);
    assertTrue(result.fountainLtDecoded);
  }
}

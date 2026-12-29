/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.codes.FsstCodec;
import org.dcp.examples.PublicDatasetSupport;
import org.junit.Test;

public class FsstCodecTest {

  @Test
  public void testFsstRealTextFixture() throws Exception {
    final String text =
        new String(PublicDatasetSupport.readResource("/public/README.md"), StandardCharsets.UTF_8);
    final byte[] input = (text + text + text + text).getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = CodecTestSupport.encode(new FsstCodec(), input);
    assertArrayEquals(input, CodecTestSupport.decode(new FsstCodec(), encoded, input.length));
    assertTrue("Expected FSST compression on repeated real text", encoded.length < input.length);
  }

  @Test
  public void testFsstSmallInputs() {
    final byte[][] inputs = {
      new byte[0],
      "a".getBytes(StandardCharsets.US_ASCII),
      "abcabcabc".getBytes(StandardCharsets.US_ASCII)
    };
    for (final byte[] input : inputs) {
      assertArrayEquals(input, CodecTestSupport.roundTrip(new FsstCodec(), input));
    }
  }
}

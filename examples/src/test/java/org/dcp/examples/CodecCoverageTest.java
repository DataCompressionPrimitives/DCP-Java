/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.test.entities.codes.CodecTestSupport;
import org.junit.Test;

public class CodecCoverageTest {

  @Test
  public void testCodecsOnPublicJpegBytes() throws Exception {
    final byte[] payload = PublicDatasetSupport.readResource("/public/libjpeg-turbo/testorig.jpg");
    int compressed = 0;
    for (final BitStreamCodec<Integer> codec : CodecShowcaseExample.codecs()) {
      final byte[] encoded = CodecTestSupport.encode(codec, payload);
      final byte[] decoded = CodecTestSupport.decode(codec, encoded, payload.length);
      assertArrayEquals(codec.getClass().getSimpleName(), payload, decoded);
      if (encoded.length < payload.length) compressed++;
    }
    assertTrue("Expected a codec to compress a real JPEG fixture", compressed >= 1);
  }

  @Test
  public void testCodecsOnSyntheticPayload() {
    final byte[] payload = CodecShowcaseExample.samplePayload();
    for (final BitStreamCodec<Integer> codec : CodecShowcaseExample.codecs()) {
      final byte[] encoded = ExampleStreams.encode(codec, payload);
      final byte[] decoded = ExampleStreams.decode(codec, encoded, payload.length);
      assertArrayEquals(codec.getClass().getSimpleName(), payload, decoded);
    }
  }

  @Test
  public void testExtendedCodecFamilyOnRealisticText() {
    final byte[] payload =
        ("Extended codecs: Tunstall, PPM, ACB, CTW, BPE, ANS, adaptive Huffman and "
                + "interleaved ANS compress symbolic and textual streams. ")
            .toString()
            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    for (final BitStreamCodec<Integer> codec : CodecShowcaseExample.extendedCodecs()) {
      final byte[] encoded = CodecTestSupport.encode(codec, payload);
      final byte[] decoded = CodecTestSupport.decode(codec, encoded, payload.length);
      assertArrayEquals(codec.getClass().getSimpleName(), payload, decoded);
    }
  }
}

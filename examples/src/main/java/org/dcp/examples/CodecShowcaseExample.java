/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.AcbCodec;
import org.dcp.entities.codes.AdaptiveHuffmanCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.CanonicalHuffmanCodec;
import org.dcp.entities.codes.CtwCodec;
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.entities.codes.InterleavedAnsCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.LzwCodec;
import org.dcp.entities.codes.PpmCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.TunstallCodec;
import org.dcp.entities.codes.ZstandardCodec;

/** Runs several core codecs over the same realistic payload to compare usability and ratios. */
public final class CodecShowcaseExample {

  private CodecShowcaseExample() {}

  public static byte[] samplePayload() {
    final StringBuilder builder = new StringBuilder();
    for (int repeat = 0; repeat < 120; repeat++) {
      builder.append("Data compression primitives: streaming codecs, symbols and math. ");
    }
    return builder.toString().getBytes(StandardCharsets.UTF_8);
  }

  public static List<BitStreamCodec<Integer>> codecs() {
    return Arrays.asList(
        new HuffmanCodec(),
        new CanonicalHuffmanCodec(),
        new RangeCodec(),
        new LzCodec(),
        new LzwCodec(),
        new BrotliCodec(),
        new SnappyCodec(),
        new ZstandardCodec());
  }

  public static List<BitStreamCodec<Integer>> extendedCodecs() {
    return Arrays.asList(
        new TunstallCodec(),
        new PpmCodec(),
        new AcbCodec(),
        new CtwCodec(),
        new BpeCodec(),
        new AnsCodec(),
        new AdaptiveHuffmanCodec(),
        new InterleavedAnsCodec());
  }

  public static void main(final String[] args) {
    final byte[] input = samplePayload();
    for (final BitStreamCodec<Integer> codec : codecs()) {
      final byte[] encoded = ExampleStreams.encode(codec, input);
      final byte[] decoded = ExampleStreams.decode(codec, encoded, input.length);
      System.out.printf(
          "%-24s %d -> %d bytes, roundtrip=%s%n",
          codec.getClass().getSimpleName(),
          input.length,
          encoded.length,
          Arrays.equals(input, decoded));
    }
  }
}

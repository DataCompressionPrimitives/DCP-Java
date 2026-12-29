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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.CanonicalHuffmanCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.LzwCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.test.entities.codes.CodecTestSupport;
import org.junit.Test;

public class RealFormatFixturesTest {

  @Test
  public void testActualMp4FixtureSignatureAndCodecs() throws Exception {
    final byte[] file = PublicDatasetSupport.readResource("/public/videolan/90rotation.mp4");
    assertTrue(file.length > 1000);
    assertEquals("ftyp", new String(file, 4, 4, StandardCharsets.US_ASCII));
    roundTripWithCoreCodecs(file);
  }

  @Test
  public void testActualVvcFixtureSignatureAndCodecs() throws Exception {
    final byte[] file = PublicDatasetSupport.readResource("/public/videolan/bbb_360p.vvc");
    assertTrue(file.length > 1000);
    assertTrue("VVC fixture should contain an Annex-B start code", containsStartCode(file));
    roundTripWithCoreCodecs(file);
  }

  @Test
  public void testActualJpeg2000FixtureSignatureAndCodecs() throws Exception {
    final byte[] file = PublicDatasetSupport.readResource("/public/openjpeg/gray.j2k");
    assertTrue(file.length > 20);
    assertEquals(0xFF, file[0] & 0xFF);
    assertEquals(0x4F, file[1] & 0xFF);
    roundTripWithCoreCodecs(file);
  }

  private static void roundTripWithCoreCodecs(final byte[] payload) {
    final List<BitStreamCodec<Integer>> codecs =
        Arrays.asList(
            new RangeCodec(),
            new LzCodec(),
            new LzwCodec(),
            new CanonicalHuffmanCodec(),
            new AnsCodec());
    for (final BitStreamCodec<Integer> codec : codecs) {
      final byte[] encoded = CodecTestSupport.encode(codec, payload);
      assertArrayEquals(
          codec.getClass().getSimpleName(),
          payload,
          CodecTestSupport.decode(codec, encoded, payload.length));
    }
  }

  private static boolean containsStartCode(final byte[] data) {
    for (int index = 0; index + 4 <= data.length; index++) {
      if (data[index] == 0
          && data[index + 1] == 0
          && data[index + 2] == 0
          && data[index + 3] == 1) {
        return true;
      }
    }
    return false;
  }
}

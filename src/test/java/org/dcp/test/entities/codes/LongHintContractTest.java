/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.BurrowsWheelerCodec;
import org.dcp.entities.codes.CanonicalHuffmanCodec;
import org.dcp.entities.codes.FsstCodec;
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.entities.codes.InterleavedAnsCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.LzwCodec;
import org.dcp.entities.codes.ShannonFanoCodec;
import org.dcp.entities.codes.SmazCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.TansCodec;
import org.dcp.entities.codes.TunstallCodec;
import org.dcp.entities.codes.VariableNameCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class LongHintContractTest {

  @Test
  public void testCheckedIntLengthBoundaries() {
    assertEquals(5, BitStreamCodecSupport.checkedIntLength(5L, "Test"));
    expectIllegal(() -> BitStreamCodecSupport.checkedIntLength(null, "Test"));
    expectIllegal(() -> BitStreamCodecSupport.checkedIntLength(-1L, "Test"));
    expectIllegal(
        () -> BitStreamCodecSupport.checkedIntLength((long) Integer.MAX_VALUE + 1L, "Test"));
  }

  @Test
  public void testOversizedArrayBackedHintsRejectedBeforeAllocation() {
    final List<BitStreamCodec<Long>> codecs =
        Arrays.asList(
            new AnsCodec(),
            new BpeCodec(),
            new BrotliCodec(),
            new BurrowsWheelerCodec(),
            new CanonicalHuffmanCodec(),
            new FsstCodec(),
            new HuffmanCodec(),
            new InterleavedAnsCodec(),
            new LzCodec(),
            new LzwCodec(),
            new ShannonFanoCodec(),
            new SmazCodec(),
            new SnappyCodec(),
            new TansCodec(),
            new TunstallCodec(),
            new VariableNameCodec());
    final long oversized = (long) Integer.MAX_VALUE + 1L;
    for (final BitStreamCodec<Long> codec : codecs) {
      try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
        expectIllegal(
            () -> codec.encodeTo(output, new ByteArrayBitInputStream(new byte[0]), oversized));
      }
    }
  }

  @Test
  public void testBufferingMarkerMatchesDocumentedCodecs() {
    final List<BitStreamCodec<Long>> buffering =
        Arrays.asList(
            new AnsCodec(),
            new BpeCodec(),
            new BrotliCodec(),
            new BurrowsWheelerCodec(),
            new CanonicalHuffmanCodec(),
            new FsstCodec(),
            new HuffmanCodec(),
            new InterleavedAnsCodec(),
            new LzCodec(),
            new LzwCodec(),
            new ShannonFanoCodec(),
            new SmazCodec(),
            new SnappyCodec(),
            new TansCodec(),
            new TunstallCodec(),
            new VariableNameCodec());
    for (final BitStreamCodec<Long> codec : buffering) {
      org.junit.Assert.assertTrue(
          codec.getClass().getSimpleName(), codec instanceof BufferingBitStreamCodec);
    }
    final BitStreamCodec<Long> streaming = new org.dcp.entities.codes.RangeCodec();
    org.junit.Assert.assertFalse(streaming instanceof BufferingBitStreamCodec);
  }

  @Test
  public void testZstandardRejectsContentAboveFrameLimit() {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegal(
          () ->
              new ZstandardCodec()
                  .encodeTo(output, new ByteArrayBitInputStream(new byte[0]), 0x1_0000_0000L));
    }
  }

  @Test
  public void testUnsigned64BitPatternsRoundTrip() {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      BitStreamCodecSupport.writeUnsigned(output, Long.MIN_VALUE, 64);
      output.flushBits();
      assertEquals(
          Long.MIN_VALUE,
          BitStreamCodecSupport.readUnsigned(
              new ByteArrayBitInputStream(output.toByteArray()), 64));
    }
  }
}

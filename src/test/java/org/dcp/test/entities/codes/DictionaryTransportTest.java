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
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.dcp.entities.bit.BufferingBitStreamCodec;
import org.dcp.entities.codes.DcbCodec;
import org.dcp.entities.codes.DczCodec;
import org.dcp.entities.codes.DictionaryTransportSupport;
import org.dcp.entities.codes.SharedDictionaryHint;
import org.dcp.entities.integrity.Sha256;
import org.junit.Test;

public class DictionaryTransportTest {

  private static byte[] sampleDictionary() {
    final StringBuilder builder = new StringBuilder();
    for (int repeat = 0; repeat < 32; repeat++) {
      builder.append("dictionary shared web assets with rolling matches and stable digests. ");
    }
    return builder.toString().getBytes(StandardCharsets.UTF_8);
  }

  @Test
  public void testDcbAndDczRoundTripAndHeaders() {
    final byte[] dictionary = sampleDictionary();
    final byte[] content =
        new StringBuilder()
            .append("HTTP shared dictionary content: ")
            .append(new String(dictionary, StandardCharsets.UTF_8))
            .append(" with change.")
            .toString()
            .getBytes(StandardCharsets.UTF_8);
    final SharedDictionaryHint hint = new SharedDictionaryHint(dictionary, content.length);
    assertArrayEquals(dictionary, hint.dictionary());
    assertArrayEquals(Sha256.digest(dictionary), hint.digest());
    assertEquals(content.length, hint.contentLength());

    final DcbCodec dcb = new DcbCodec();
    final DczCodec dcz = new DczCodec();
    assertTrue(dcb instanceof BufferingBitStreamCodec);
    assertTrue(dcz instanceof BufferingBitStreamCodec);
    final byte[] dcbEncoded = CodecTestSupport.encode(dcb, content, hint);
    final byte[] dczEncoded = CodecTestSupport.encode(dcz, content, hint);
    assertArrayEquals(content, CodecTestSupport.decode(dcb, dcbEncoded, hint));
    assertArrayEquals(content, CodecTestSupport.decode(dcz, dczEncoded, hint));
    assertTrue(dcbEncoded.length > 36);
    assertTrue(dczEncoded.length > 40);
    assertArrayEquals(new byte[] {(byte) 0xFF, 0x44, 0x43, 0x42}, Arrays.copyOf(dcbEncoded, 4));
    assertArrayEquals(
        new byte[] {0x5E, 0x2A, 0x4D, 0x18, 0x20, 0x00, 0x00, 0x00}, Arrays.copyOf(dczEncoded, 8));
    assertArrayEquals(Sha256.digest(dictionary), Arrays.copyOfRange(dcbEncoded, 4, 36));
    assertArrayEquals(Sha256.digest(dictionary), Arrays.copyOfRange(dczEncoded, 8, 40));
  }

  @Test
  public void testEmptyContentAndDictionaryCopyIsolation() {
    final byte[] dictionary = sampleDictionary();
    final byte[] original = dictionary.clone();
    final SharedDictionaryHint hint = new SharedDictionaryHint(dictionary, 0);
    dictionary[0] ^= 0x7F;
    assertArrayEquals(original, hint.dictionary());
    assertArrayEquals(
        new byte[0],
        CodecTestSupport.decode(
            new DcbCodec(), CodecTestSupport.encode(new DcbCodec(), new byte[0], hint), hint));
    assertArrayEquals(
        new byte[0],
        CodecTestSupport.decode(
            new DczCodec(), CodecTestSupport.encode(new DczCodec(), new byte[0], hint), hint));
  }

  @Test
  public void testDigestMagicAndTruncationRejection() {
    final byte[] dictionary = sampleDictionary();
    final byte[] content = "dictionary payload".getBytes(StandardCharsets.UTF_8);
    final SharedDictionaryHint hint = new SharedDictionaryHint(dictionary, content.length);
    final byte[] alternate = dictionary.clone();
    alternate[0] ^= 0x01;
    final SharedDictionaryHint wrongDictionary =
        new SharedDictionaryHint(alternate, content.length);
    final byte[] dcbEncoded = CodecTestSupport.encode(new DcbCodec(), content, hint);
    final byte[] dczEncoded = CodecTestSupport.encode(new DczCodec(), content, hint);
    expectIllegal(() -> CodecTestSupport.decode(new DcbCodec(), dcbEncoded, wrongDictionary));
    expectIllegal(() -> CodecTestSupport.decode(new DczCodec(), dczEncoded, wrongDictionary));
    final byte[] badMagic = dcbEncoded.clone();
    badMagic[0] ^= 1;
    expectIllegal(() -> CodecTestSupport.decode(new DcbCodec(), badMagic, hint));
    expectIllegal(
        () -> CodecTestSupport.decode(new DcbCodec(), Arrays.copyOf(dcbEncoded, 3), hint));
    expectIllegal(
        () -> CodecTestSupport.decode(new DczCodec(), Arrays.copyOf(dczEncoded, 5), hint));
    expectIllegal(() -> CodecTestSupport.decode(new DcbCodec(), dcbEncoded, null));
    expectIllegal(() -> CodecTestSupport.encode(new DcbCodec(), content, null));
  }

  @Test
  public void testDictionaryHintValidation() {
    expectIllegal(() -> new SharedDictionaryHint(null, 1));
    expectIllegal(() -> new SharedDictionaryHint(new byte[] {1}, -1));
    expectIllegal(
        () -> {
          try (org.dcp.io.impl.ByteArrayBitOutputStream output =
              new org.dcp.io.impl.ByteArrayBitOutputStream()) {
            new DcbCodec()
                .encodeTo(output, new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), null);
          }
        });
  }

  @Test
  public void testHeaderHelpersAndRollingMatchRatio() {
    final byte[] dictionary = sampleDictionary();
    final String available = DictionaryTransportSupport.availableDictionaryHeader(dictionary);
    assertTrue(available.startsWith(":") && available.endsWith(":"));
    assertTrue(DictionaryTransportSupport.matchesAvailableDictionary(available, dictionary));
    assertFalse(DictionaryTransportSupport.matchesAvailableDictionary(available, new byte[] {1}));
    assertFalse(DictionaryTransportSupport.matchesAvailableDictionary("invalid", dictionary));
    assertFalse(DictionaryTransportSupport.matchesAvailableDictionary(":not-base64:", dictionary));
    assertEquals(
        "match=\"/assets/*\"", DictionaryTransportSupport.useAsDictionaryHeader("/assets/*"));
    assertTrue(
        DictionaryTransportSupport.useAsDictionaryMatches("match=\"/assets/*\"", "/assets/app.js"));
    assertTrue(
        DictionaryTransportSupport.useAsDictionaryMatches(
            "match=\"/assets/app.js\"", "/assets/app.js"));
    assertFalse(
        DictionaryTransportSupport.useAsDictionaryMatches("match=\"/assets/*\"", "/other/app.js"));
    assertFalse(DictionaryTransportSupport.useAsDictionaryMatches("invalid", "/assets/app.js"));
    expectIllegal(() -> DictionaryTransportSupport.availableDictionaryHeader(null));
    expectIllegal(() -> DictionaryTransportSupport.matchesAvailableDictionary(null, dictionary));
    expectIllegal(() -> DictionaryTransportSupport.matchesAvailableDictionary(available, null));
    expectIllegal(() -> DictionaryTransportSupport.useAsDictionaryHeader(""));
    expectIllegal(() -> DictionaryTransportSupport.useAsDictionaryHeader("a\"b"));
    expectIllegal(() -> DictionaryTransportSupport.useAsDictionaryMatches(null, "/a"));
    expectIllegal(() -> DictionaryTransportSupport.useAsDictionaryMatches("match=\"a\"", null));

    final byte[] content =
        new StringBuilder()
            .append("prefix ")
            .append(new String(dictionary, StandardCharsets.UTF_8))
            .append(" suffix")
            .toString()
            .getBytes(StandardCharsets.UTF_8);
    final double ratio = DictionaryTransportSupport.dictionaryMatchRatio(dictionary, content);
    assertTrue("Expected high rolling-hash dictionary match ratio: " + ratio, ratio > 0.8);
    assertEquals(
        0.0, DictionaryTransportSupport.dictionaryMatchRatio(new byte[] {1, 2}, content), 0.0);
    expectIllegal(() -> DictionaryTransportSupport.dictionaryMatchRatio(null, content));
    expectIllegal(() -> DictionaryTransportSupport.dictionaryMatchRatio(dictionary, null));
  }
}

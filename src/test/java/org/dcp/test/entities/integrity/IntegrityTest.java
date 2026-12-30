/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.integrity;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;
import org.dcp.entities.integrity.Crc;
import org.dcp.entities.integrity.Sha256;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.junit.Test;

public class IntegrityTest {

  @Test
  public void testCrc32MatchesJdk() {
    final Crc crc = Crc.crc32();
    assertEquals(32, crc.width());
    assertEquals(0x04C11DB7L, crc.polynomial());
    assertEquals(0xFFFFFFFFL, crc.initialValue());
    assertTrue(crc.reflectInput());
    assertTrue(crc.reflectOutput());
    assertEquals(0xFFFFFFFFL, crc.xorOut());
    for (final byte[] input :
        new byte[][] {
          new byte[0],
          "123456789".getBytes(StandardCharsets.US_ASCII),
          "compression primitives".getBytes(StandardCharsets.UTF_8),
          new byte[257]
        }) {
      final CRC32 reference = new CRC32();
      reference.update(input);
      assertEquals(reference.getValue(), crc.compute(input));
      assertEquals(
          crc.compute(input), crc.compute(Arrays.copyOf(input, input.length), 0, input.length));
    }
  }

  @Test
  public void testFt8CrcAndBitLengths() {
    final Crc ft8 = Crc.ft8();
    assertEquals(14, ft8.width());
    assertEquals(0x2757L, ft8.polynomial());
    assertEquals(0L, ft8.initialValue());
    assertFalse(ft8.reflectInput());
    assertFalse(ft8.reflectOutput());
    assertEquals(0L, ft8.xorOut());
    assertEquals(
        ft8.compute(new byte[] {(byte) 0xAB, 0x3C}),
        Crc.of(14, 0x6757L, 0L, false, false, 0L).compute(new byte[] {(byte) 0xAB, 0x3C}));
    final byte[] aligned = {0x12, 0x34, (byte) 0xFE, 0x7B};
    assertEquals(ft8.compute(aligned), ft8.computeBits(aligned, aligned.length * 8));
    final byte[] payload = new byte[12];
    for (int index = 0; index < payload.length; index++) {
      payload[index] = (byte) (index * 37 + 11);
    }
    final long crc77 = ft8.computeBits(payload, 77);
    final long crc82 = ft8.computeBits(payload, 82);
    assertTrue(crc77 >= 0 && crc77 < (1L << 14));
    assertTrue(crc82 >= 0 && crc82 < (1L << 14));
    assertEquals(0L, ft8.initialValue());
    assertTrue(ft8.compute(new byte[0]) == 0L);
  }

  @Test
  public void testCrcValidationAndRangeErrors() {
    expectIllegalOrBounds(() -> Crc.of(0, 1, 0, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(33, 1, 0, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(14, -1, 0, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(14, 0x8000L, 0, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(14, 0, 0, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(14, 0x6757L, 0x4000L, false, false, 0));
    expectIllegalOrBounds(() -> Crc.of(14, 0x6757L, 0, false, false, 0x4000L));
    final Crc crc = Crc.ft8();
    expectIllegalOrBounds(() -> crc.compute(null));
    expectIllegalOrBounds(() -> crc.compute(null, 0, 0));
    expectIllegalOrBounds(() -> crc.compute(new byte[2], -1, 1));
    expectIllegalOrBounds(() -> crc.compute(new byte[2], 0, -1));
    expectIllegalOrBounds(() -> crc.compute(new byte[2], 1, 2));
    expectIllegalOrBounds(() -> crc.computeBits(null, 1));
    expectIllegalOrBounds(() -> crc.computeBits(new byte[1], -1));
    expectIllegalOrBounds(() -> crc.computeBits(new byte[1], 9));
  }

  @Test
  public void testSha256KnownVectorsAndRange() {
    assertEquals(
        "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        Sha256.hex(Sha256.digest(new byte[0])));
    assertEquals(
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        Sha256.hex(Sha256.digest("abc".getBytes(StandardCharsets.US_ASCII))));
    final byte[] input = "range based sha-256".getBytes(StandardCharsets.UTF_8);
    assertTrue(Sha256.matches(Sha256.digest(input), Sha256.digest(input, 0, input.length)));
    final byte[] wrong = Sha256.digest(input);
    wrong[0] ^= 0x01;
    assertFalse(Sha256.matches(wrong, Sha256.digest(input)));
    expectIllegalOrBounds(() -> Sha256.digest(null));
    expectIllegalOrBounds(() -> Sha256.digest(null, 0, 0));
    expectIllegalOrBounds(() -> Sha256.digest(new byte[2], -1, 1));
    expectIllegalOrBounds(() -> Sha256.digest(new byte[2], 0, -1));
    expectIllegalOrBounds(() -> Sha256.digest(new byte[2], 1, 2));
    expectIllegalOrBounds(() -> Sha256.hex(null));
    expectIllegalOrBounds(() -> Sha256.matches(null, new byte[32]));
    expectIllegalOrBounds(() -> Sha256.matches(new byte[32], null));
  }

  @Test
  public void testSha256StreamingDigest() {
    final byte[] input = new byte[9000];
    for (int index = 0; index < input.length; index++) {
      input[index] = (byte) (index * 13 + 7);
    }
    assertTrue(
        Sha256.matches(
            Sha256.digest(input), Sha256.digest(new ByteArrayBitInputStream(input), input.length)));
    assertTrue(
        Sha256.matches(
            Sha256.digest(new byte[0]),
            Sha256.digest(new ByteArrayBitInputStream(new byte[0]), 0)));
    expectIllegalOrBounds(() -> Sha256.digest(new ByteArrayBitInputStream(new byte[1]), 2));
    expectIllegalOrBounds(() -> Sha256.digest((org.dcp.io.BitInputStream) null, 0));
    expectIllegalOrBounds(() -> Sha256.digest(new ByteArrayBitInputStream(new byte[1]), -1));
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.radio;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.dcp.test.TestAssertions.expectIllegalState;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.radio.XorFountainCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class XorFountainCodecTest {

  @Test
  public void testPartialDecodeBeforeFullRank() {
    final byte[] data = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
    final XorFountainCodec.Symbol[] symbols = XorFountainCodec.encode(data, 4, 4, 7L);
    final XorFountainCodec.Decoder decoder = new XorFountainCodec.Decoder(3, 4);
    assertTrue(decoder.addSymbol(symbols[0]));
    assertTrue(decoder.addSymbol(symbols[1]));
    final byte[][] partial = decoder.decodePartial();
    assertEquals(3, partial.length);
    assertNotNull(partial[0]);
    assertNotNull(partial[1]);
    assertNull(partial[2]);
    assertArrayEquals(symbols[0].data(), partial[0]);
    assertArrayEquals(symbols[1].data(), partial[1]);
    assertTrue(decoder.addSymbol(symbols[2]));
    final byte[][] complete = decoder.decodePartial();
    assertNotNull(complete[0]);
    assertNotNull(complete[1]);
    assertNotNull(complete[2]);
    assertArrayEquals(data, decoder.decode(data.length));
  }

  @Test
  public void testStreamCodecWithHint() throws Exception {
    final byte[] data = new byte[1500];
    for (int index = 0; index < data.length; index++) {
      data[index] = (byte) ((index * 31 + 7) & 0xFF);
    }
    final int blockSize = 64;
    final XorFountainCodec.Hint hint =
        new XorFountainCodec.Hint(blockSize, data.length, 25 * 5, 12345L);
    final XorFountainCodec.StreamCodec codec = new XorFountainCodec.StreamCodec();
    final byte[] encoded;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.encodeTo(output, new ByteArrayBitInputStream(data), hint);
      encoded = output.toByteArray();
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.decodeFrom(new ByteArrayBitInputStream(encoded), output, hint);
      assertArrayEquals(data, output.toByteArray());
    }
    final byte[] badMagic = encoded.clone();
    badMagic[0] = 'X';
    expectIllegal(
        () ->
            codec.decodeFrom(
                new ByteArrayBitInputStream(badMagic), new ByteArrayBitOutputStream(), hint));
    final byte[] badVersion = encoded.clone();
    badVersion[8] = 2;
    expectIllegal(
        () ->
            codec.decodeFrom(
                new ByteArrayBitInputStream(badVersion), new ByteArrayBitOutputStream(), hint));
    expectIllegal(() -> new XorFountainCodec.Hint(0, data.length, 10, 1L));
    expectIllegal(() -> new XorFountainCodec.Hint(blockSize, 0, 10, 1L));
    expectIllegal(() -> new XorFountainCodec.Hint(blockSize, data.length, 23, 1L));
    expectIllegal(() -> codec.encodeTo(null, new ByteArrayBitInputStream(data), hint));
    expectIllegal(() -> codec.encodeTo(new ByteArrayBitOutputStream(), null, hint));
    expectIllegal(
        () ->
            codec.encodeTo(
                new ByteArrayBitOutputStream(), new ByteArrayBitInputStream(data), null));
    expectIllegal(() -> codec.decodeFrom(null, new ByteArrayBitOutputStream(), hint));
    expectIllegal(() -> codec.decodeFrom(new ByteArrayBitInputStream(encoded), null, hint));
    expectIllegal(
        () ->
            codec.decodeFrom(
                new ByteArrayBitInputStream(encoded), new ByteArrayBitOutputStream(), null));
  }

  @Test
  public void testRecoveryUnderDeterministicErasures() {
    final byte[] data = new byte[1500];
    for (int index = 0; index < data.length; index++) {
      data[index] = (byte) ((index * 17 + 11) & 0xFF);
    }
    final int blockSize = 48;
    final int blockCount = (data.length + blockSize - 1) / blockSize;
    final XorFountainCodec.Symbol[] symbols =
        XorFountainCodec.encode(data, blockSize, blockCount * 8, 0xCAFEBABEL);
    final XorFountainCodec.Decoder decoder = new XorFountainCodec.Decoder(blockCount, blockSize);
    final java.util.Random erasures = new java.util.Random(0x5EEDL);
    for (int index = 0; index < symbols.length; index++) {
      if (erasures.nextInt(10) < 3) continue;
      decoder.addSymbol(symbols[index]);
    }
    assertTrue("Expected erased symbol set to span all blocks", decoder.isComplete());
    assertEquals(blockCount, decoder.rank());
    assertArrayEquals(data, decoder.decode(data.length));
  }

  @Test
  public void testDuplicateSymbolDoesNotIncreaseRank() {
    final byte[] data = {1, 2, 3, 4, 5};
    final XorFountainCodec.Symbol[] symbols = XorFountainCodec.encode(data, 4, 4, 7L);
    final XorFountainCodec.Decoder decoder = new XorFountainCodec.Decoder(2, 4);
    assertTrue(decoder.addSymbol(symbols[0]));
    final int rank = decoder.rank();
    assertFalse(decoder.addSymbol(symbols[0]));
    assertEquals(rank, decoder.rank());
  }

  @Test
  public void testXorFountainSystematicAndLtDecode() {
    final byte[] data = new byte[1000];
    for (int index = 0; index < data.length; index++) {
      data[index] = (byte) ((index * 31 + 7) & 0xFF);
    }
    final int blockSize = 64;
    final int blockCount = (data.length + blockSize - 1) / blockSize;
    final XorFountainCodec.Symbol[] symbols =
        XorFountainCodec.encode(data, blockSize, blockCount * 5, 12345L);
    assertEquals(blockCount * 5, symbols.length);
    final XorFountainCodec.Decoder systematic = new XorFountainCodec.Decoder(blockCount, blockSize);
    for (int index = 0; index < blockCount; index++) {
      assertTrue(systematic.addSymbol(symbols[index]));
    }
    assertTrue(systematic.isComplete());
    assertEquals(blockCount, systematic.rank());
    assertArrayEquals(data, systematic.decode(data.length));
    final XorFountainCodec.Decoder lt = new XorFountainCodec.Decoder(blockCount, blockSize);
    for (int index = blockCount; index < symbols.length; index++) {
      lt.addSymbol(symbols[index]);
    }
    assertTrue("Expected LT symbols to recover all blocks", lt.isComplete());
    assertArrayEquals(data, lt.decode(data.length));
    int selectedCount = 0;
    for (final boolean selected : XorFountainCodec.subsetForSymbol(blockCount, 9999)) {
      if (selected) selectedCount++;
    }
    assertTrue(selectedCount >= 1 && selectedCount <= blockCount);
    assertArrayEquals(new boolean[] {false, true, false}, XorFountainCodec.subsetForSymbol(3, 1));
    expectIllegal(() -> XorFountainCodec.encode(null, 8, 2, 1L));
    expectIllegal(() -> XorFountainCodec.encode(new byte[0], 8, 2, 1L));
    expectIllegal(() -> XorFountainCodec.encode(data, 0, 2, 1L));
    expectIllegal(() -> XorFountainCodec.encode(data, blockSize, blockCount - 1, 1L));
    expectIllegal(() -> XorFountainCodec.subsetForSymbol(0, 1));
    expectIllegal(() -> new XorFountainCodec.Decoder(0, 4));
    expectIllegal(() -> new XorFountainCodec.Decoder(1, 0));
    expectIllegal(() -> new XorFountainCodec.Symbol(0, null));
    final XorFountainCodec.Decoder incomplete = new XorFountainCodec.Decoder(2, 4);
    expectIllegalState(() -> incomplete.decode());
    expectIllegal(() -> incomplete.addSymbol(null));
    expectIllegal(() -> incomplete.addSymbol(new XorFountainCodec.Symbol(0, new byte[3])));
    expectIllegal(() -> new XorFountainCodec.Decoder(1, 2).decode(3));
    final XorFountainCodec.Decoder conflicting = new XorFountainCodec.Decoder(1, 2);
    assertTrue(conflicting.addSymbol(new XorFountainCodec.Symbol(0, new byte[] {1, 2})));
    expectIllegal(() -> conflicting.addSymbol(new XorFountainCodec.Symbol(5, new byte[] {3, 4})));
    expectIllegal(() -> conflicting.decode(-1));
  }
}

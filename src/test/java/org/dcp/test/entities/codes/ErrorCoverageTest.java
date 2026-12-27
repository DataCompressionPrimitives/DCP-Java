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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.DeltaCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.dcp.entities.primitives.CommaInteger;
import org.dcp.entities.primitives.EscapeInteger;
import org.dcp.entities.primitives.StartStopInteger;
import org.dcp.io.impl.MockBitInputStream;
import org.junit.Test;

public class ErrorCoverageTest {

  private static byte[] bytes(final int... values) {
    final byte[] result = new byte[values.length];
    for (int index = 0; index < values.length; index++) result[index] = (byte) values[index];
    return result;
  }

  private static void expectIllegal(final Runnable action, final String message) {
    try {
      action.run();
      fail(message);
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testSnappyMalformed() {
    expectIllegal(() -> CodecTestSupport.decodeRaw(new SnappyCodec(), null), "null rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(0x80)),
        "truncated varint rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(0x80, 0x80, 0x80, 0x80, 0x80, 0x80)),
        "too long varint rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(0xFF, 0xFF, 0xFF, 0xFF, 0x0F)),
        "varint length out of range rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(1, 0x04)),
        "truncated literal data rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(1, 0xF0)),
        "truncated literal length rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(1, 0xF4, 0xFF, 0xFF, 0xFF, 0xFF)),
        "literal length out of range rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(1, 0x00)),
        "truncated data before second tag rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(8, 1 | (0 << 2))),
        "truncated literal data in second tag rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(new SnappyCodec(), bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x05)),
        "copy2 truncated rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x07, 4, 0)),
        "copy4 truncated rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x01, 0)),
        "copy1 truncated rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x01, 5)),
        "invalid copy offset rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x11, 4)),
        "copy overruns output rejected");
    expectIllegal(
        () ->
            CodecTestSupport.decodeRaw(
                new SnappyCodec(), bytes(9, 0x0C, 'a', 'b', 'c', 'd', 0x02, 4, 0)),
        "copy overruns output length rejected");

    // Valid copy1 and copy4 elements.
    final byte[] copy1 = bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x01, 4);
    assertArrayEquals(
        "abcdabcd".getBytes(java.nio.charset.StandardCharsets.US_ASCII),
        CodecTestSupport.decodeRaw(new SnappyCodec(), copy1));
    final byte[] copy4 = bytes(8, 0x0C, 'a', 'b', 'c', 'd', 0x0F, 4, 0, 0, 0);
    assertArrayEquals(
        "abcdabcd".getBytes(java.nio.charset.StandardCharsets.US_ASCII),
        CodecTestSupport.decodeRaw(new SnappyCodec(), copy4));
  }

  private static void writeLE(
      final ByteArrayOutputStream output, final long value, final int count) {
    for (int index = 0; index < count; index++) {
      output.write((int) ((value >>> (8 * index)) & 0xFF));
    }
  }

  @Test
  public void testZstandardMalformedAndHeaderVariants() {
    expectIllegal(() -> CodecTestSupport.decodeRaw(new ZstandardCodec(), null), "null rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), new byte[2]),
        "short frame rejected");
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), bytes(0, 0, 0, 0, 0, 0, 0, 0, 0)),
        "bad magic rejected");
    final byte[] base = bytes(0x28, 0xB5, 0x2F, 0xFD);
    final ByteArrayOutputStream reserved = new ByteArrayOutputStream();
    reserved.write(base, 0, base.length);
    reserved.write(0xA8);
    writeLE(reserved, 0, 4);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), reserved.toByteArray()),
        "reserved bit rejected");
    final ByteArrayOutputStream checksum = new ByteArrayOutputStream();
    checksum.write(base, 0, base.length);
    checksum.write(0xA4);
    writeLE(checksum, 0, 4);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), checksum.toByteArray()),
        "checksum rejected");
    final ByteArrayOutputStream truncatedFrame = new ByteArrayOutputStream();
    truncatedFrame.write(base, 0, base.length);
    truncatedFrame.write(0xA0);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), truncatedFrame.toByteArray()),
        "truncated fcs rejected");

    // Non-single-segment frame with window descriptor and no FCS: empty raw block.
    final ByteArrayOutputStream emptyFrame = new ByteArrayOutputStream();
    emptyFrame.write(base, 0, base.length);
    emptyFrame.write(0x00);
    emptyFrame.write(0x00);
    emptyFrame.write(0x01);
    emptyFrame.write(0x00);
    emptyFrame.write(0x00);
    assertArrayEquals(
        new byte[0], CodecTestSupport.decodeRaw(new ZstandardCodec(), emptyFrame.toByteArray()));
    // Window descriptor truncated.
    final ByteArrayOutputStream windowTruncated = new ByteArrayOutputStream();
    windowTruncated.write(base, 0, base.length);
    windowTruncated.write(0x00);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), windowTruncated.toByteArray()),
        "truncated window rejected");
    // Dictionary id truncated.
    final ByteArrayOutputStream dictTruncated = new ByteArrayOutputStream();
    dictTruncated.write(base, 0, base.length);
    dictTruncated.write(0x21);
    dictTruncated.write(0x00);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), dictTruncated.toByteArray()),
        "truncated dictionary rejected");

    // 2-byte FCS and 8-byte FCS frames.
    final byte[] data300 = new byte[300];
    for (int index = 0; index < 300; index++) data300[index] = (byte) (index + 1);
    final ByteArrayOutputStream fcs2 = new ByteArrayOutputStream();
    fcs2.write(base, 0, base.length);
    fcs2.write(0x60);
    writeLE(fcs2, 300 - 256, 2);
    final int header = 1 | (300 << 3);
    writeLE(fcs2, header, 3);
    fcs2.write(data300, 0, 300);
    assertArrayEquals(
        data300, CodecTestSupport.decodeRaw(new ZstandardCodec(), fcs2.toByteArray()));

    final ByteArrayOutputStream fcs8 = new ByteArrayOutputStream();
    fcs8.write(base, 0, base.length);
    fcs8.write(0xE0);
    writeLE(fcs8, 0, 8);
    writeLE(fcs8, 1, 3);
    assertArrayEquals(
        new byte[0], CodecTestSupport.decodeRaw(new ZstandardCodec(), fcs8.toByteArray()));

    // Block errors.
    final ByteArrayOutputStream compressedBlock = new ByteArrayOutputStream();
    compressedBlock.write(base, 0, base.length);
    compressedBlock.write(0xA0);
    writeLE(compressedBlock, 0, 4);
    writeLE(compressedBlock, 1 | (2 << 1), 3);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), compressedBlock.toByteArray()),
        "compressed block rejected");
    final ByteArrayOutputStream reservedBlock = new ByteArrayOutputStream();
    reservedBlock.write(base, 0, base.length);
    reservedBlock.write(0xA0);
    writeLE(reservedBlock, 0, 4);
    writeLE(reservedBlock, 1 | (3 << 1), 3);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), reservedBlock.toByteArray()),
        "reserved block rejected");
    final ByteArrayOutputStream rawTruncated = new ByteArrayOutputStream();
    rawTruncated.write(base, 0, base.length);
    rawTruncated.write(0xA0);
    writeLE(rawTruncated, 5, 4);
    writeLE(rawTruncated, 1 | (5 << 3), 3);
    rawTruncated.write(1);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), rawTruncated.toByteArray()),
        "raw block truncated rejected");
    final ByteArrayOutputStream rleTruncated = new ByteArrayOutputStream();
    rleTruncated.write(base, 0, base.length);
    rleTruncated.write(0xA0);
    writeLE(rleTruncated, 5, 4);
    writeLE(rleTruncated, 1 | (1 << 1) | (5 << 3), 3);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), rleTruncated.toByteArray()),
        "rle block truncated rejected");
    final ByteArrayOutputStream blockHeaderTruncated = new ByteArrayOutputStream();
    blockHeaderTruncated.write(base, 0, base.length);
    blockHeaderTruncated.write(0xA0);
    writeLE(blockHeaderTruncated, 0, 4);
    blockHeaderTruncated.write(1);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), blockHeaderTruncated.toByteArray()),
        "block header truncated rejected");
    final ByteArrayOutputStream sizeMismatch = new ByteArrayOutputStream();
    sizeMismatch.write(base, 0, base.length);
    sizeMismatch.write(0xA0);
    writeLE(sizeMismatch, 2, 4);
    writeLE(sizeMismatch, 1, 3);
    sizeMismatch.write(7);
    expectIllegal(
        () -> CodecTestSupport.decodeRaw(new ZstandardCodec(), sizeMismatch.toByteArray()),
        "content size mismatch rejected");
  }

  @Test
  public void testAnsMalformed() {
    expectIllegal(() -> CodecTestSupport.decode(new AnsCodec(), null, 1), "null rejected");
    expectIllegal(() -> CodecTestSupport.decode(new AnsCodec(), new byte[0], 1), "short rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), new byte[0], -1),
        "length out of range rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(), 1),
        "truncated frequency count rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(0, 0), 1),
        "zero frequency count rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(1, 1), 1), "too many symbols rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(0, 1, 65), 1),
        "truncated frequency table rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(0, 1, 65, 0, 0), 1),
        "zero frequency rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(0, 1, 65, 0x10, 0x01), 1),
        "frequency above total rejected");
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), bytes(0, 1, 65, 0, 1), 1),
        "frequency sum invalid rejected");
    final byte[] validTable = bytes(0, 1, 65, 0x10, 0x00);
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), validTable, 1), "truncated state rejected");
    final byte[] smallState = new byte[2 + 3 + 4];
    smallState[1] = 1;
    smallState[2] = 65;
    smallState[3] = 0x10;
    smallState[4] = 0;
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), smallState, 1), "small state rejected");

    // Stresses normalization while sum > total (many rare symbols plus one dominant).
    final byte[] skewed = new byte[10000];
    Arrays.fill(skewed, (byte) 'a');
    for (int symbol = 1; symbol < 256; symbol++) {
      skewed[symbol - 1] = (byte) symbol;
    }
    assertArrayEquals(skewed, CodecTestSupport.roundTrip(new AnsCodec(), skewed));

    // Truncated renorm stream.
    final byte[] sample = "hello hello hello".getBytes();
    final byte[] encoded = CodecTestSupport.encode(new AnsCodec(), sample);
    final byte[] truncated = Arrays.copyOf(encoded, encoded.length - 1);
    expectIllegal(
        () -> CodecTestSupport.decode(new AnsCodec(), truncated, sample.length),
        "truncated ANS renorm rejected");
  }

  @Test
  public void testNumericErrorBranches() {
    expectIllegal(() -> new CommaInteger(-1, 2), "negative comma value rejected");
    expectIllegal(() -> new CommaInteger(1, 0), "chunk size 0 rejected");
    expectIllegal(() -> new CommaInteger(1, 64), "chunk size >63 rejected");
    expectIllegal(() -> CommaInteger.sizeInBitsForValue(-1, 2), "negative comma size rejected");
    final StringBuilder digits = new StringBuilder();
    for (int repeat = 0; repeat < 45; repeat++) digits.append("10");
    digits.append("11");
    expectIllegal(
        () -> new CommaInteger(0, 2).readFrom(new MockBitInputStream(digits.toString())),
        "comma overflow rejected");
    assertEquals(new CommaInteger(5, 2), new CommaInteger(5, 2));
    assertEquals("5", new CommaInteger(5, 2).toString());
    assertEquals(2, new CommaInteger(5, 2).getChunkSizeInBits());

    expectIllegal(() -> new EscapeInteger(-1, 3), "negative escape value rejected");
    expectIllegal(() -> new EscapeInteger(0), "empty escape blocks rejected");
    expectIllegal(() -> new EscapeInteger(0, (int[]) null), "null escape blocks rejected");
    expectIllegal(() -> new EscapeInteger(0, 0), "escape width 0 rejected");
    expectIllegal(() -> new EscapeInteger(0, 64), "escape width 64 rejected");
    expectIllegal(() -> EscapeInteger.sizeInBitsForValue(-1, 3), "negative escape size rejected");
    expectIllegal(
        () -> EscapeInteger.sizeInBitsForValue(15, 3, 3), "escape value too large rejected");
    final EscapeInteger escape = new EscapeInteger(5, 3, 7);
    assertArrayEquals(new int[] {3, 7}, escape.getBlockBits());
    assertEquals(escape, new EscapeInteger(5, 3, 7));
    assertEquals(escape, java.lang.Integer.valueOf(5));
    assertEquals("5", escape.toString());
    final EscapeInteger wideEscape = new EscapeInteger(Long.MAX_VALUE, 63);
    assertArrayEquals(new int[] {63}, wideEscape.getBlockBits());

    expectIllegal(() -> new StartStopInteger(-1, 2), "negative startstop rejected");
    expectIllegal(() -> new StartStopInteger(0), "empty startstop rejected");
    expectIllegal(() -> new StartStopInteger(0, (int[]) null), "null startstop rejected");
    expectIllegal(() -> new StartStopInteger(0, -1), "negative step rejected");
    expectIllegal(() -> new StartStopInteger(0, 40, 30), "overflow step rejected");
    expectIllegal(() -> new StartStopInteger(Long.MAX_VALUE, 63, 1), "non-final width 63 rejected");
    expectIllegal(() -> new StartStopInteger(10, 1, 1), "value out of stages rejected");
    final StartStopInteger startStop = new StartStopInteger(5, 2, 3);
    assertEquals(startStop, new StartStopInteger(5, 2, 3));
    assertEquals(startStop, java.lang.Integer.valueOf(5));
    assertEquals("5", startStop.toString());
    assertEquals(6, StartStopInteger.sizeInBitsForValue(5, 2, 3));

    expectIllegal(
        () -> DeltaCodec.readFrom(new MockBitInputStream(""), 0), "invalid delta width rejected");
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.bit;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.dcp.entities.bit.SeekableChunkCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class SeekableChunkCodecTest {

  private static byte[][] sampleInputs() {
    final byte[] single = {77};
    final byte[] skewed = new byte[129];
    for (int index = 0; index < skewed.length; index++) {
      skewed[index] = (byte) (index % 11 == 0 ? 3 : 0);
    }
    final byte[] uniform = new byte[90];
    for (int index = 0; index < uniform.length; index++) {
      uniform[index] = (byte) (index & 0xFF);
    }
    return new byte[][] {new byte[0], single, skewed, uniform};
  }

  private static int expectedChunkCount(final int length, final int chunkSize) {
    return length == 0 ? 0 : (length + chunkSize - 1) / chunkSize;
  }

  @Test
  public void testArrayRoundTripAndRandomAccess() {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    for (final byte[] input : sampleInputs()) {
      for (final int chunkSize : new int[] {1, 7, 64, 1000}) {
        final byte[] container = codec.encode(input, chunkSize);
        assertEquals(expectedChunkCount(input.length, chunkSize), codec.chunkCount(container));
        assertEquals(chunkSize, codec.chunkSize(container));
        assertEquals(input.length, codec.totalLength(container));
        assertArrayEquals(input, codec.decode(container));
        for (int chunkIndex = 0; chunkIndex < codec.chunkCount(container); chunkIndex++) {
          final int begin = chunkIndex * chunkSize;
          final int end = Math.min(input.length, begin + chunkSize);
          assertArrayEquals(
              Arrays.copyOfRange(input, begin, end), codec.decodeChunk(container, chunkIndex));
        }
      }
    }
  }

  @Test
  public void testStreamingEncodeDecodeAndHintValidation() {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    final byte[] input = "streamed independent chunks 0123456789".getBytes();
    final byte[] container;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.encodeTo(
          output, new ByteArrayBitInputStream(input), new SeekableChunkCodec.Hint(input.length, 5));
      container = output.toByteArray();
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.decodeFrom(new ByteArrayBitInputStream(container), output, null);
      assertArrayEquals(input, output.toByteArray());
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.decodeFrom(
          new ByteArrayBitInputStream(container),
          output,
          new SeekableChunkCodec.Hint(input.length, 5));
      assertArrayEquals(input, output.toByteArray());
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegalOrBounds(
          () ->
              codec.decodeFrom(
                  new ByteArrayBitInputStream(container),
                  output,
                  new SeekableChunkCodec.Hint(input.length, 6)));
    }
  }

  @Test
  public void testParallelEncodeAndDecode() throws Exception {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    final byte[] input = new byte[300];
    for (int index = 0; index < input.length; index++) {
      input[index] = (byte) ((index * 31) ^ (index >>> 2));
    }
    final ExecutorService executor = Executors.newFixedThreadPool(4);
    try {
      final byte[] sequential = codec.encode(input, 17);
      final byte[] parallel = codec.encode(input, 17, executor);
      assertArrayEquals(sequential, parallel);
      assertArrayEquals(input, codec.decode(parallel));
      assertArrayEquals(input, codec.decode(parallel, executor));
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  public void testCorruptedHeaderAndTruncatedPayload() {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    final byte[] input = "corruption checks".getBytes();
    final byte[] container = codec.encode(input, 4);
    final byte[] badMagic = container.clone();
    badMagic[0] ^= 0x01;
    expectIllegalOrBounds(() -> codec.decode(badMagic));
    final byte[] badVersion = container.clone();
    badVersion[4] = 2;
    expectIllegalOrBounds(() -> codec.decode(badVersion));
    final byte[] zeroChunkSize = container.clone();
    zeroChunkSize[5] = 0;
    zeroChunkSize[6] = 0;
    zeroChunkSize[7] = 0;
    zeroChunkSize[8] = 0;
    expectIllegalOrBounds(() -> codec.decode(zeroChunkSize));
    expectIllegalOrBounds(() -> codec.decode(Arrays.copyOf(container, 3)));
    expectIllegalOrBounds(() -> codec.decode(Arrays.copyOf(container, container.length - 1)));
    expectIllegalOrBounds(() -> codec.decode(Arrays.copyOf(container, container.length + 1)));
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegalOrBounds(
          () ->
              codec.decodeFrom(
                  new ByteArrayBitInputStream(Arrays.copyOf(container, container.length - 1)),
                  output,
                  null));
    }
  }

  @Test
  public void testInvalidArgumentsAndBounds() {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    expectIllegalOrBounds(() -> new SeekableChunkCodec(null));
    expectIllegalOrBounds(() -> new SeekableChunkCodec.Hint(-1, 4));
    expectIllegalOrBounds(() -> new SeekableChunkCodec.Hint(4, 0));
    expectIllegalOrBounds(() -> codec.encode(null, 4));
    expectIllegalOrBounds(() -> codec.encode(new byte[0], 0));
    expectIllegalOrBounds(() -> codec.decode(null));
    expectIllegalOrBounds(() -> codec.decodeChunk(null, 0));
    final byte[] container = codec.encode(new byte[] {1, 2, 3}, 2);
    expectIllegalOrBounds(() -> codec.decodeChunk(container, -1));
    expectIllegalOrBounds(() -> codec.decodeChunk(container, codec.chunkCount(container)));
    final SeekableChunkCodec.Hint oversized =
        new SeekableChunkCodec.Hint((long) java.lang.Integer.MAX_VALUE + 1L, 4);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegalOrBounds(
          () -> codec.encodeTo(output, new ByteArrayBitInputStream(new byte[0]), oversized));
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegalOrBounds(
          () -> codec.encodeTo(output, new ByteArrayBitInputStream(new byte[0]), null));
    }
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      expectIllegalOrBounds(
          () ->
              codec.decodeFrom(
                  new ByteArrayBitInputStream(container),
                  output,
                  new SeekableChunkCodec.Hint(3, 3)));
      codec.encodeTo(
          new ByteArrayBitOutputStream(),
          new ByteArrayBitInputStream(new byte[0]),
          new SeekableChunkCodec.Hint(0, 1));
    }
  }

  @Test
  public void testEmptyContainerAndZeroLengthHint() {
    final SeekableChunkCodec codec = new SeekableChunkCodec(new RangeCodec());
    final byte[] container = codec.encode(new byte[0], 8);
    assertEquals(0, codec.chunkCount(container));
    assertEquals(0, codec.decode(container).length);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      codec.encodeTo(
          output, new ByteArrayBitInputStream(new byte[0]), new SeekableChunkCodec.Hint(0, 8));
      assertArrayEquals(container, output.toByteArray());
    }
  }
}

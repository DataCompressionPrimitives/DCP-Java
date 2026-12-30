/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.BiFunction;
import org.dcp.entities.bit.SeekableChunkCodec;
import org.dcp.entities.codes.AcbCodec;
import org.dcp.entities.codes.AdaptiveHuffmanCodec;
import org.dcp.entities.codes.AlpCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.ArithmeticCodec;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.BurrowsWheelerCodec;
import org.dcp.entities.codes.ByteStreamSplit;
import org.dcp.entities.codes.CabacCodec;
import org.dcp.entities.codes.CanonicalHuffmanCodec;
import org.dcp.entities.codes.CtwCodec;
import org.dcp.entities.codes.DmcCodec;
import org.dcp.entities.codes.FrameOfReference;
import org.dcp.entities.codes.FsstCodec;
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.entities.codes.InterleavedAnsCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.LzwCodec;
import org.dcp.entities.codes.MorseCodec;
import org.dcp.entities.codes.MoveToFrontCodec;
import org.dcp.entities.codes.NgramCodec;
import org.dcp.entities.codes.PpmCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.codes.RunLengthCodec;
import org.dcp.entities.codes.ShannonFanoCodec;
import org.dcp.entities.codes.SmazCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.StreamDeltaEncoder;
import org.dcp.entities.codes.TunstallCodec;
import org.dcp.entities.codes.VariableNameCodec;
import org.dcp.entities.codes.VaricodeCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.dcp.entities.primitives.Base128Varint;
import org.dcp.entities.transform.BitStreamTransform;
import org.dcp.entities.transform.ChainedBitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.dcp.test.entities.codes.CodecTestSupport;
import org.junit.Test;

public class LargeDataPerformanceTest {

  private static byte[] repetitiveText(final int size) {
    final StringBuilder builder = new StringBuilder(size);
    final String line =
        "Data compression primitives make large data systems practical and reusable. ";
    while (builder.length() < size) {
      builder.append(line);
    }
    return builder.substring(0, size).getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] uppercaseText(final int size) {
    return new String(repetitiveText(size), StandardCharsets.US_ASCII)
        .toUpperCase(java.util.Locale.ROOT)
        .getBytes(StandardCharsets.US_ASCII);
  }

  private static byte[] runs(final int size) {
    final byte[] data = new byte[size];
    int position = 0;
    int symbol = 0;
    while (position < size) {
      final int run = Math.min(size - position, 100 + (symbol * 37) % 1000);
      for (int index = 0; index < run; index++) data[position++] = (byte) symbol;
      symbol = (symbol + 1) % 251;
    }
    return data;
  }

  private static byte[] binaryRamp(final int size) {
    final byte[] data = new byte[size];
    for (int index = 0; index < size; index++) {
      data[index] = (byte) ((index * 31 + (index >>> 8) * 17) & 0xFF);
    }
    return data;
  }

  private static <T> void checkRoundTrip(
      final String name,
      final byte[] input,
      final BiFunction<byte[], Integer, byte[]> encoder,
      final BiFunction<byte[], Integer, byte[]> decoder,
      final long maxMillis) {
    final long start = System.nanoTime();
    final byte[] encoded = encoder.apply(input, 0);
    final byte[] decoded = decoder.apply(encoded, input.length);
    final long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;
    assertArrayEquals(name, input, decoded);
    assertTrue(
        String.format("%s took %d ms (limit %d ms)", name, elapsedMillis, maxMillis),
        elapsedMillis <= maxMillis);
  }

  @Test
  public void testHugeDataInMemoryPerformance() {
    final byte[] text = repetitiveText(512 * 1024);
    final byte[] binary = binaryRamp(256 * 1024);
    final byte[] runData = runs(1024 * 1024);

    checkRoundTrip(
        "RLE",
        runData,
        (data, hint) -> CodecTestSupport.encode(new RunLengthCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new RunLengthCodec(), data, hint),
        10000);
    checkRoundTrip(
        "MTF",
        text,
        (data, hint) -> CodecTestSupport.encode(new MoveToFrontCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new MoveToFrontCodec(), data, hint),
        15000);
    checkRoundTrip(
        "StreamDelta",
        binary,
        (data, hint) -> CodecTestSupport.encode(new StreamDeltaEncoder(), data),
        (data, hint) -> CodecTestSupport.decode(new StreamDeltaEncoder(), data, hint),
        5000);
    checkRoundTrip(
        "LZ",
        text,
        (data, hint) -> CodecTestSupport.encode(new LzCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new LzCodec(), data, hint),
        10000);
    checkRoundTrip(
        "Brotli",
        text,
        (data, hint) -> CodecTestSupport.encode(new BrotliCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new BrotliCodec(), data, hint),
        10000);
    checkRoundTrip(
        "Snappy",
        text,
        (data, hint) -> CodecTestSupport.encode(new SnappyCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new SnappyCodec(), data, hint),
        10000);
    checkRoundTrip(
        "Zstandard",
        text,
        (data, hint) -> CodecTestSupport.encode(new ZstandardCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new ZstandardCodec(), data, hint),
        5000);
    checkRoundTrip(
        "Huffman",
        text,
        (data, hint) -> CodecTestSupport.encode(new HuffmanCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new HuffmanCodec(), data, hint),
        15000);
    checkRoundTrip(
        "ShannonFano",
        text,
        (data, hint) -> CodecTestSupport.encode(new ShannonFanoCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new ShannonFanoCodec(), data, hint),
        15000);
    checkRoundTrip(
        "Ans",
        text,
        (data, hint) -> CodecTestSupport.encode(new AnsCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new AnsCodec(), data, hint),
        15000);
    checkRoundTrip(
        "Tans",
        text,
        (data, hint) -> CodecTestSupport.encode(new org.dcp.entities.codes.TansCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new org.dcp.entities.codes.TansCodec(), data, hint),
        30000);
    checkRoundTrip(
        "CanonicalHuffman",
        text,
        (data, hint) -> CodecTestSupport.encode(new CanonicalHuffmanCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new CanonicalHuffmanCodec(), data, hint),
        20000);
    checkRoundTrip(
        "AdaptiveHuffman",
        repetitiveText(16 * 1024),
        (data, hint) -> CodecTestSupport.encode(new AdaptiveHuffmanCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new AdaptiveHuffmanCodec(), data, hint),
        30000);
    checkRoundTrip(
        "InterleavedAns",
        text,
        (data, hint) -> CodecTestSupport.encode(new InterleavedAnsCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new InterleavedAnsCodec(), data, hint),
        30000);
    checkRoundTrip(
        "Lzw",
        repetitiveText(256 * 1024),
        (data, hint) -> CodecTestSupport.encode(new LzwCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new LzwCodec(), data, hint),
        30000);
    checkRoundTrip(
        "Fsst",
        repetitiveText(128 * 1024),
        (data, hint) -> CodecTestSupport.encode(new FsstCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new FsstCodec(), data, hint),
        30000);
    checkRoundTrip(
        "Smaz",
        repetitiveText(256 * 1024),
        (data, hint) -> CodecTestSupport.encode(new SmazCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new SmazCodec(), data, hint),
        20000);
    checkRoundTrip(
        "VariableName",
        repetitiveText(256 * 1024),
        (data, hint) -> CodecTestSupport.encode(new VariableNameCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new VariableNameCodec(), data, hint),
        20000);
    checkRoundTrip(
        "Varicode",
        repetitiveText(512 * 1024),
        (data, hint) -> CodecTestSupport.encode(new VaricodeCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new VaricodeCodec(), data, hint),
        15000);
    checkRoundTrip(
        "Morse",
        uppercaseText(32 * 1024),
        (data, hint) -> CodecTestSupport.encode(new MorseCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new MorseCodec(), data, hint),
        20000);

    final byte[] medium = repetitiveText(128 * 1024);
    checkRoundTrip(
        "Arithmetic",
        medium,
        (data, hint) -> CodecTestSupport.encode(new ArithmeticCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new ArithmeticCodec(), data, hint),
        30000);
    checkRoundTrip(
        "Range",
        medium,
        (data, hint) -> CodecTestSupport.encode(new RangeCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new RangeCodec(), data, hint),
        30000);
    checkRoundTrip(
        "CABAC",
        medium,
        (data, hint) -> CodecTestSupport.encode(new CabacCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new CabacCodec(), data, hint),
        15000);
    checkRoundTrip(
        "DMC",
        medium,
        (data, hint) -> CodecTestSupport.encode(new DmcCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new DmcCodec(), data, hint),
        15000);
    checkRoundTrip(
        "ACB",
        medium,
        (data, hint) -> CodecTestSupport.encode(new AcbCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new AcbCodec(), data, hint),
        15000);
    checkRoundTrip(
        "BWT",
        medium,
        (data, hint) -> CodecTestSupport.encode(new BurrowsWheelerCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new BurrowsWheelerCodec(), data, hint),
        10000);

    final byte[] small = repetitiveText(32 * 1024);
    checkRoundTrip(
        "Ctw",
        repetitiveText(16 * 1024),
        (data, hint) -> CodecTestSupport.encode(new CtwCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new CtwCodec(), data, hint),
        30000);
    checkRoundTrip(
        "Tunstall",
        small,
        (data, hint) -> CodecTestSupport.encode(new TunstallCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new TunstallCodec(), data, hint),
        10000);
    checkRoundTrip(
        "BPE",
        repetitiveText(16 * 1024),
        (data, hint) -> CodecTestSupport.encode(new BpeCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new BpeCodec(), data, hint),
        15000);
    checkRoundTrip(
        "Ngram",
        small,
        (data, hint) -> CodecTestSupport.encode(new NgramCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new NgramCodec(), data, hint),
        15000);
    checkRoundTrip(
        "PPM",
        repetitiveText(16 * 1024),
        (data, hint) -> CodecTestSupport.encode(new PpmCodec(), data),
        (data, hint) -> CodecTestSupport.decode(new PpmCodec(), data, hint),
        15000);
  }

  @Test
  public void testGcPressureAndRetention() throws Exception {
    final byte[] data = repetitiveText(256 * 1024);
    final Runtime runtime = Runtime.getRuntime();
    long baselineUsed = 0;
    for (int iteration = 0; iteration < 8; iteration++) {
      byte[] encoded = CodecTestSupport.encode(new SnappyCodec(), data);
      assertArrayEquals(
          "Snappy GC iteration " + iteration,
          data,
          CodecTestSupport.decode(new SnappyCodec(), encoded, data.length));
      encoded = CodecTestSupport.encode(new LzCodec(), data);
      assertArrayEquals(
          "LZ GC iteration " + iteration,
          data,
          CodecTestSupport.decode(new LzCodec(), encoded, data.length));
      encoded = CodecTestSupport.encode(new ZstandardCodec(), data);
      assertArrayEquals(
          "Zstd GC iteration " + iteration,
          data,
          CodecTestSupport.decode(new ZstandardCodec(), encoded, data.length));
      encoded = null;
      System.gc();
      Thread.sleep(5);
      final long used = runtime.totalMemory() - runtime.freeMemory();
      if (iteration == 0) {
        baselineUsed = used;
      } else {
        assertTrue(
            String.format("Memory grew unexpectedly: %d bytes", used - baselineUsed),
            used - baselineUsed < 128L * 1024 * 1024);
      }
    }
  }

  @Test
  public void testFileCompressionRoundTrip() throws Exception {
    final byte[] fileData = repetitiveText(64 * 1024);
    final Path source = Files.createTempFile("dcp-source-", ".txt");
    final Path compressed = Files.createTempFile("dcp-compressed-", ".bin");
    try {
      Files.write(source, fileData);
      final byte[] fromDisk = Files.readAllBytes(source);
      assertArrayEquals(fileData, fromDisk);

      final java.util.List<BiFunction<byte[], Integer, byte[]>> encoders =
          java.util.Arrays.asList(
              (data, hint) -> CodecTestSupport.encode(new HuffmanCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new ArithmeticCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new AnsCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new RangeCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new LzCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new SnappyCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new ZstandardCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new BrotliCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new CanonicalHuffmanCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new InterleavedAnsCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new LzwCodec(), data),
              (data, hint) -> CodecTestSupport.encode(new FsstCodec(), data));
      final java.util.List<BiFunction<byte[], Integer, byte[]>> decoders =
          java.util.Arrays.asList(
              (data, hint) -> CodecTestSupport.decode(new HuffmanCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new ArithmeticCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new AnsCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new RangeCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new LzCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new SnappyCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new ZstandardCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new BrotliCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new CanonicalHuffmanCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new InterleavedAnsCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new LzwCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new FsstCodec(), data, hint));
      int compressedCount = 0;
      for (int codec = 0; codec < encoders.size(); codec++) {
        final byte[] encoded = encoders.get(codec).apply(fromDisk, 0);
        Files.write(compressed, encoded);
        final byte[] readBack = Files.readAllBytes(compressed);
        assertArrayEquals(fromDisk, decoders.get(codec).apply(readBack, fromDisk.length));
        if (encoded.length < fromDisk.length) compressedCount++;
      }
      assertTrue("Expected most codecs to compress the file", compressedCount >= 6);
    } finally {
      Files.deleteIfExists(source);
      Files.deleteIfExists(compressed);
    }
  }

  @Test
  public void testNewGenerationCodecsLargeScalePerformance() {
    final int intCount = 200_000;
    final int[] ints = new int[intCount];
    for (int index = 0; index < intCount; index++) {
      ints[index] = index / 3 - 1000;
    }
    long start = System.nanoTime();
    byte[] encoded;
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      FrameOfReference.writeInts(output, ints, 1024);
      encoded = output.toByteArray();
    }
    final int[] decodedInts = FrameOfReference.readInts(new ByteArrayBitInputStream(encoded));
    assertArrayEquals("FOR ints", ints, decodedInts);
    assertElapsed("FOR ints", start, 10000);

    final int longCount = 100_000;
    final long[] longs = new long[longCount];
    for (int index = 0; index < longCount; index++) {
      longs[index] = (index / 5L) - 1_000_000L;
    }
    start = System.nanoTime();
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      FrameOfReference.writeLongs(output, longs, 512);
      encoded = output.toByteArray();
    }
    final long[] decodedLongs = FrameOfReference.readLongs(new ByteArrayBitInputStream(encoded));
    assertArrayEquals("FOR longs", longs, decodedLongs);
    assertElapsed("FOR longs", start, 10000);

    final int floatCount = 120_000;
    final float[] floats = new float[floatCount];
    for (int index = 0; index < floatCount; index++) {
      floats[index] = (float) Math.sin(index * 0.013) * 100.0f;
    }
    start = System.nanoTime();
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      ByteStreamSplit.writeFloats(output, floats);
      encoded = output.toByteArray();
    }
    final float[] decodedFloats = ByteStreamSplit.readFloats(new ByteArrayBitInputStream(encoded));
    assertEquals("BSS float count", floats.length, decodedFloats.length);
    for (int index = 0; index < floats.length; index++) {
      assertEquals(
          "BSS float " + index,
          Float.floatToRawIntBits(floats[index]),
          Float.floatToRawIntBits(decodedFloats[index]));
    }
    assertElapsed("ByteStreamSplit floats", start, 10000);

    final int doubleCount = 80_000;
    final double[] doubles = new double[doubleCount];
    for (int index = 0; index < doubleCount; index++) {
      doubles[index] = (index % 10_000) / 100.0;
    }
    start = System.nanoTime();
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      AlpCodec.writeDoubles(output, doubles);
      encoded = output.toByteArray();
    }
    final double[] decodedDoubles = AlpCodec.readDoubles(new ByteArrayBitInputStream(encoded));
    assertEquals("ALP double count", doubles.length, decodedDoubles.length);
    for (int index = 0; index < doubles.length; index++) {
      assertEquals(
          "ALP double " + index,
          Double.doubleToRawLongBits(doubles[index]),
          Double.doubleToRawLongBits(decodedDoubles[index]));
    }
    assertElapsed("ALP doubles", start, 30000);

    final long[] varints = new long[100_000];
    for (int index = 0; index < varints.length; index++) {
      varints[index] = ((index * 37L) % 100_000L) - 50_000L;
    }
    start = System.nanoTime();
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      for (final long value : varints) {
        Base128Varint.writeSigned(output, value);
      }
      encoded = output.toByteArray();
    }
    final BitInputStream varintInput = new ByteArrayBitInputStream(encoded);
    for (int index = 0; index < varints.length; index++) {
      assertEquals("Varint " + index, varints[index], Base128Varint.readSigned(varintInput));
    }
    assertElapsed("Base128Varint", start, 10000);

    final byte[] largeText = repetitiveText(256 * 1024);
    final SeekableChunkCodec chunked = new SeekableChunkCodec(new LzCodec());
    start = System.nanoTime();
    final byte[] container = chunked.encode(largeText, 4096);
    final byte[] decodedChunked = chunked.decode(container);
    assertArrayEquals("SeekableChunkCodec", largeText, decodedChunked);
    assertEquals(64, chunked.chunkCount(container));
    assertArrayEquals(
        "SeekableChunkCodec random access",
        Arrays.copyOfRange(largeText, 17 * 4096, 18 * 4096),
        chunked.decodeChunk(container, 17));
    assertElapsed("SeekableChunkCodec", start, 30000);

    final ChainedBitStreamCodec<Long> chained =
        new ChainedBitStreamCodec<>(new RangeCodec(), new XorTransform(0x5A));
    start = System.nanoTime();
    final byte[] chainEncoded = CodecTestSupport.encode(chained, repetitiveText(128 * 1024));
    assertArrayEquals(
        "ChainedBitStreamCodec",
        repetitiveText(128 * 1024),
        CodecTestSupport.decode(chained, chainEncoded, 128 * 1024));
    assertElapsed("ChainedBitStreamCodec", start, 30000);
  }

  private static void assertElapsed(
      final String name, final long startNanos, final long maxMillis) {
    final long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000L;
    assertTrue(
        String.format("%s took %d ms (limit %d ms)", name, elapsedMillis, maxMillis),
        elapsedMillis <= maxMillis);
  }

  private static final class XorTransform implements BitStreamTransform<Long> {
    private final int key;

    XorTransform(final int key) {
      this.key = key;
    }

    @Override
    public void forward(final BitOutputStream out, final BitInputStream in, final Long hint) {
      if (hint == null || hint < 0) {
        throw new IllegalArgumentException("XOR hint must be non-negative.");
      }
      for (long index = 0; index < hint; index++) {
        out.writeByte((in.readByte() ^ key) & 0xFF);
      }
    }

    @Override
    public void inverse(final BitOutputStream out, final BitInputStream in, final Long hint) {
      forward(out, in, hint);
    }
  }
}

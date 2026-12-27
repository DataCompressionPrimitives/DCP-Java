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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiFunction;
import org.dcp.entities.codes.AcbCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.ArithmeticCodec;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.BurrowsWheelerCodec;
import org.dcp.entities.codes.CabacCodec;
import org.dcp.entities.codes.DmcCodec;
import org.dcp.entities.codes.HuffmanCodec;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.MoveToFrontCodec;
import org.dcp.entities.codes.NgramCodec;
import org.dcp.entities.codes.PpmCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.codes.RunLengthCodec;
import org.dcp.entities.codes.ShannonFanoCodec;
import org.dcp.entities.codes.SnappyCodec;
import org.dcp.entities.codes.TunstallCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.dcp.entities.specialized.StreamDeltaEncoder;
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
              (data, hint) -> CodecTestSupport.encode(new BrotliCodec(), data));
      final java.util.List<BiFunction<byte[], Integer, byte[]>> decoders =
          java.util.Arrays.asList(
              (data, hint) -> CodecTestSupport.decode(new HuffmanCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new ArithmeticCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new AnsCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new RangeCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new LzCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new SnappyCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new ZstandardCodec(), data, hint),
              (data, hint) -> CodecTestSupport.decode(new BrotliCodec(), data, hint));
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
}

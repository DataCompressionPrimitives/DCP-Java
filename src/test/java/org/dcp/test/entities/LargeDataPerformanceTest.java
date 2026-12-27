/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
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
    final byte[] decoded = decoder.apply(encoded, 0);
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
        (data, hint) -> RunLengthCodec.encode(data),
        (data, hint) -> RunLengthCodec.decode(data),
        10000);
    checkRoundTrip(
        "MTF",
        text,
        (data, hint) -> MoveToFrontCodec.encode(data),
        (data, hint) -> MoveToFrontCodec.decode(data),
        15000);
    checkRoundTrip(
        "StreamDelta",
        binary,
        (data, hint) -> StreamDeltaEncoder.encode(data),
        (data, hint) -> StreamDeltaEncoder.decode(data),
        5000);
    checkRoundTrip(
        "LZ",
        text,
        (data, hint) -> LzCodec.encode(data),
        (data, hint) -> LzCodec.decode(data),
        10000);
    checkRoundTrip(
        "Brotli",
        text,
        (data, hint) -> BrotliCodec.encode(data),
        (data, hint) -> BrotliCodec.decode(data),
        10000);
    checkRoundTrip(
        "Snappy",
        text,
        (data, hint) -> SnappyCodec.encode(data),
        (data, hint) -> SnappyCodec.decode(data),
        10000);
    checkRoundTrip(
        "Zstandard",
        text,
        (data, hint) -> ZstandardCodec.encode(data),
        (data, hint) -> ZstandardCodec.decode(data),
        5000);
    checkRoundTrip(
        "Huffman",
        text,
        (data, hint) -> HuffmanCodec.encode(data),
        (data, hint) -> HuffmanCodec.decode(data),
        15000);
    checkRoundTrip(
        "ShannonFano",
        text,
        (data, hint) -> ShannonFanoCodec.encode(data),
        (data, hint) -> ShannonFanoCodec.decode(data),
        15000);
    checkRoundTrip(
        "Ans",
        text,
        (data, hint) -> AnsCodec.encode(data),
        (data, hint) -> AnsCodec.decode(data),
        15000);

    final byte[] medium = repetitiveText(128 * 1024);
    checkRoundTrip(
        "Arithmetic",
        medium,
        (data, hint) -> ArithmeticCodec.encode(data),
        (data, hint) -> ArithmeticCodec.decode(data),
        30000);
    checkRoundTrip(
        "Range",
        medium,
        (data, hint) -> RangeCodec.encode(data),
        (data, hint) -> RangeCodec.decode(data),
        30000);
    checkRoundTrip(
        "CABAC",
        medium,
        (data, hint) -> CabacCodec.encode(data),
        (data, hint) -> CabacCodec.decode(data),
        15000);
    checkRoundTrip(
        "DMC",
        medium,
        (data, hint) -> DmcCodec.encode(data),
        (data, hint) -> DmcCodec.decode(data),
        15000);
    checkRoundTrip(
        "ACB",
        medium,
        (data, hint) -> AcbCodec.encode(data),
        (data, hint) -> AcbCodec.decode(data),
        15000);
    checkRoundTrip(
        "BWT",
        medium,
        (data, hint) -> BurrowsWheelerCodec.encode(data),
        (data, hint) -> BurrowsWheelerCodec.decode(data),
        10000);

    final byte[] small = repetitiveText(32 * 1024);
    checkRoundTrip(
        "Tunstall",
        small,
        (data, hint) -> TunstallCodec.encode(data),
        (data, hint) -> TunstallCodec.decode(data),
        10000);
    checkRoundTrip(
        "BPE",
        repetitiveText(16 * 1024),
        (data, hint) -> BpeCodec.encode(data),
        (data, hint) -> BpeCodec.decode(data),
        15000);
    checkRoundTrip(
        "Ngram",
        small,
        (data, hint) -> NgramCodec.encode(data),
        (data, hint) -> NgramCodec.decode(data),
        15000);
    checkRoundTrip(
        "PPM",
        repetitiveText(16 * 1024),
        (data, hint) -> PpmCodec.encode(data),
        (data, hint) -> PpmCodec.decode(data),
        15000);
  }

  @Test
  public void testGcPressureAndRetention() throws Exception {
    final byte[] data = repetitiveText(256 * 1024);
    final Runtime runtime = Runtime.getRuntime();
    long baselineUsed = 0;
    for (int iteration = 0; iteration < 8; iteration++) {
      byte[] encoded = SnappyCodec.encode(data);
      assertArrayEquals("Snappy GC iteration " + iteration, data, SnappyCodec.decode(encoded));
      encoded = LzCodec.encode(data);
      assertArrayEquals("LZ GC iteration " + iteration, data, LzCodec.decode(encoded));
      encoded = ZstandardCodec.encode(data);
      assertArrayEquals("Zstd GC iteration " + iteration, data, ZstandardCodec.decode(encoded));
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
              (data, hint) -> HuffmanCodec.encode(data),
              (data, hint) -> ArithmeticCodec.encode(data),
              (data, hint) -> AnsCodec.encode(data),
              (data, hint) -> RangeCodec.encode(data),
              (data, hint) -> LzCodec.encode(data),
              (data, hint) -> SnappyCodec.encode(data),
              (data, hint) -> ZstandardCodec.encode(data),
              (data, hint) -> BrotliCodec.encode(data));
      final java.util.List<BiFunction<byte[], Integer, byte[]>> decoders =
          java.util.Arrays.asList(
              (data, hint) -> HuffmanCodec.decode(data),
              (data, hint) -> ArithmeticCodec.decode(data),
              (data, hint) -> AnsCodec.decode(data),
              (data, hint) -> RangeCodec.decode(data),
              (data, hint) -> LzCodec.decode(data),
              (data, hint) -> SnappyCodec.decode(data),
              (data, hint) -> ZstandardCodec.decode(data),
              (data, hint) -> BrotliCodec.decode(data));
      int compressedCount = 0;
      for (int codec = 0; codec < encoders.size(); codec++) {
        final byte[] encoded = encoders.get(codec).apply(fromDisk, 0);
        Files.write(compressed, encoded);
        final byte[] readBack = Files.readAllBytes(compressed);
        assertArrayEquals(fromDisk, decoders.get(codec).apply(readBack, 0));
        if (encoded.length < fromDisk.length) compressedCount++;
      }
      assertTrue("Expected most codecs to compress the file", compressedCount >= 6);
    } finally {
      Files.deleteIfExists(source);
      Files.deleteIfExists(compressed);
    }
  }
}

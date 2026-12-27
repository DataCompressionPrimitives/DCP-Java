/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.image;

import java.io.ByteArrayOutputStream;

/** Minimal baseline-JPEG encoder for 8-bit grayscale images. */
public final class JpegEncoder {

  private static final int[] ZIGZAG = {
    0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5,
    12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
    35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51,
    58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47, 55, 62, 63
  };

  private static final int[] QUANTIZATION = {
    16, 11, 10, 16, 24, 40, 51, 61,
    12, 12, 14, 19, 26, 58, 60, 55,
    14, 13, 16, 24, 40, 57, 69, 56,
    14, 17, 22, 29, 51, 87, 80, 62,
    18, 22, 37, 56, 68, 109, 103, 77,
    24, 35, 55, 64, 81, 104, 113, 92,
    49, 64, 78, 87, 103, 121, 120, 101,
    72, 92, 95, 98, 112, 100, 103, 99
  };

  private static final int[] DC_BITS = {0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0};
  private static final int[] DC_VALUES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};

  private static final int[] AC_BITS = {0, 2, 1, 3, 3, 2, 4, 3, 5, 5, 4, 4, 0, 0, 1, 125};
  private static final int[] AC_VALUES = {
    0x01, 0x02, 0x03, 0x00, 0x04, 0x11, 0x05, 0x12, 0x21, 0x31, 0x41, 0x06, 0x13, 0x51, 0x61, 0x07,
    0x22, 0x71, 0x14, 0x32, 0x81, 0x91, 0xa1, 0x08, 0x23, 0x42, 0xb1, 0xc1, 0x15, 0x52, 0xd1, 0xf0,
    0x24, 0x33, 0x62, 0x72, 0x82, 0x09, 0x0a, 0x16, 0x17, 0x18, 0x19, 0x1a, 0x25, 0x26, 0x27, 0x28,
    0x29, 0x2a, 0x34, 0x35, 0x36, 0x37, 0x38, 0x39, 0x3a, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x49,
    0x4a, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59, 0x5a, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68, 0x69,
    0x6a, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7a, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88, 0x89,
    0x8a, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0xa2, 0xa3, 0xa4, 0xa5, 0xa6, 0xa7,
    0xa8, 0xa9, 0xaa, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xc2, 0xc3, 0xc4, 0xc5,
    0xc6, 0xc7, 0xc8, 0xc9, 0xca, 0xd2, 0xd3, 0xd4, 0xd5, 0xd6, 0xd7, 0xd8, 0xd9, 0xda, 0xe1, 0xe2,
    0xe3, 0xe4, 0xe5, 0xe6, 0xe7, 0xe8, 0xe9, 0xea, 0xf1, 0xf2, 0xf3, 0xf4, 0xf5, 0xf6, 0xf7, 0xf8,
    0xf9, 0xfa
  };

  private static final int[] DC_CODE = new int[256];
  private static final int[] DC_LENGTH = new int[256];
  private static final int[] AC_CODE = new int[256];
  private static final int[] AC_LENGTH = new int[256];

  static {
    buildHuffman(DC_BITS, DC_VALUES, DC_CODE, DC_LENGTH);
    buildHuffman(AC_BITS, AC_VALUES, AC_CODE, AC_LENGTH);
  }

  private JpegEncoder() {}

  private static void buildHuffman(
      final int[] bits, final int[] values, final int[] codes, final int[] lengths) {
    int code = 0;
    int valueIndex = 0;
    for (int length = 1; length <= 16; length++) {
      for (int count = 0; count < bits[length - 1]; count++) {
        final int symbol = values[valueIndex++] & 0xFF;
        codes[symbol] = code;
        lengths[symbol] = length;
        code++;
      }
      code <<= 1;
    }
  }

  public static byte[] encode(final int width, final int height, final int[] pixels) {
    if (width <= 0 || height <= 0 || pixels == null || pixels.length != width * height) {
      throw new IllegalArgumentException("Invalid grayscale image dimensions.");
    }
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    writeMarker(out, 0xD8);
    writeApp0(out);
    writeDqt(out);
    writeSof0(out, width, height);
    writeDht(out, 0x00, DC_BITS, DC_VALUES);
    writeDht(out, 0x10, AC_BITS, AC_VALUES);
    writeSos(out);

    final JpegBitWriter bits = new JpegBitWriter(out);
    final double[] block = new double[64];
    final int[] coefficients = new int[64];
    int previousDc = 0;
    for (int blockY = 0; blockY < height; blockY += 8) {
      for (int blockX = 0; blockX < width; blockX += 8) {
        for (int y = 0; y < 8; y++) {
          for (int x = 0; x < 8; x++) {
            final int px = Math.min(width - 1, blockX + x);
            final int py = Math.min(height - 1, blockY + y);
            block[y * 8 + x] = (pixels[py * width + px] & 0xFF) - 128.0;
          }
        }
        forwardDct(block);
        for (final int index : ZIGZAG) {
          final int natural = index;
          final int u = natural & 7;
          final int v = natural >>> 3;
          final double value = block[natural] / QUANTIZATION[natural];
          coefficients[natural] = (int) Math.round(value);
        }
        int dc = coefficients[0];
        encodeBlock(bits, dc - previousDc, coefficients);
        previousDc = dc;
      }
    }
    bits.finish();
    writeMarker(out, 0xD9);
    return out.toByteArray();
  }

  private static void encodeBlock(
      final JpegBitWriter bits, final int dcDifference, final int[] coefficients) {
    final int dcCategory = category(dcDifference);
    bits.write(DC_CODE[dcCategory], DC_LENGTH[dcCategory]);
    bits.writeMagnitude(dcDifference, dcCategory);
    int zeroRun = 0;
    for (int zigzagIndex = 1; zigzagIndex < 64; zigzagIndex++) {
      final int value = coefficients[ZIGZAG[zigzagIndex]];
      if (value == 0) {
        zeroRun++;
        continue;
      }
      while (zeroRun >= 16) {
        bits.write(AC_CODE[0xF0], AC_LENGTH[0xF0]);
        zeroRun -= 16;
      }
      final int category = category(value);
      final int symbol = (zeroRun << 4) | category;
      bits.write(AC_CODE[symbol], AC_LENGTH[symbol]);
      bits.writeMagnitude(value, category);
      zeroRun = 0;
    }
    if (zeroRun > 0) {
      bits.write(AC_CODE[0x00], AC_LENGTH[0x00]);
    }
  }

  private static int category(final int value) {
    int magnitude = Math.abs(value);
    int category = 0;
    while (magnitude > 0) {
      category++;
      magnitude >>>= 1;
    }
    return category;
  }

  private static void forwardDct(final double[] block) {
    final double[] cosine = new double[64];
    for (int u = 0; u < 8; u++) {
      for (int x = 0; x < 8; x++) {
        cosine[u * 8 + x] = Math.cos(((2 * x + 1) * u * Math.PI) / 16.0);
      }
    }
    final double[] temp = new double[64];
    for (int y = 0; y < 8; y++) {
      for (int u = 0; u < 8; u++) {
        double sum = 0.0;
        for (int x = 0; x < 8; x++) sum += block[y * 8 + x] * cosine[u * 8 + x];
        temp[y * 8 + u] = sum;
      }
    }
    for (int v = 0; v < 8; v++) {
      final double cv = v == 0 ? 1.0 / Math.sqrt(2.0) : 1.0;
      for (int u = 0; u < 8; u++) {
        final double cu = u == 0 ? 1.0 / Math.sqrt(2.0) : 1.0;
        double sum = 0.0;
        for (int y = 0; y < 8; y++) sum += temp[y * 8 + u] * cosine[v * 8 + y];
        block[v * 8 + u] = 0.25 * cu * cv * sum;
      }
    }
  }

  private static void writeMarker(final ByteArrayOutputStream out, final int marker) {
    out.write(0xFF);
    out.write(marker);
  }

  private static void writeLength(
      final ByteArrayOutputStream out, final int length, final byte[] body) {
    out.write((length >>> 8) & 0xFF);
    out.write(length & 0xFF);
    out.write(body, 0, body.length);
  }

  private static void writeApp0(final ByteArrayOutputStream out) {
    writeMarker(out, 0xE0);
    out.write(0);
    out.write(16);
    final byte[] body = {'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1, 0, 1, 0, 0};
    out.write(body, 0, body.length);
  }

  private static void writeDqt(final ByteArrayOutputStream out) {
    writeMarker(out, 0xDB);
    out.write(0);
    out.write(67);
    out.write(0);
    for (final int index : ZIGZAG) out.write(QUANTIZATION[index]);
  }

  private static void writeSof0(
      final ByteArrayOutputStream out, final int width, final int height) {
    writeMarker(out, 0xC0);
    out.write(0);
    out.write(11);
    out.write(8);
    out.write((height >>> 8) & 0xFF);
    out.write(height & 0xFF);
    out.write((width >>> 8) & 0xFF);
    out.write(width & 0xFF);
    out.write(1);
    out.write(1);
    out.write(0x11);
    out.write(0);
  }

  private static void writeDht(
      final ByteArrayOutputStream out, final int tableInfo, final int[] bits, final int[] values) {
    writeMarker(out, 0xC4);
    out.write(0);
    out.write(3 + 16 + values.length);
    out.write(tableInfo);
    for (final int count : bits) out.write(count);
    for (final int value : values) out.write(value);
  }

  private static void writeSos(final ByteArrayOutputStream out) {
    writeMarker(out, 0xDA);
    out.write(0);
    out.write(8);
    out.write(1);
    out.write(1);
    out.write(0);
    out.write(0);
    out.write(63);
    out.write(0);
  }

  private static final class JpegBitWriter {
    private final ByteArrayOutputStream output;
    private int current = 0;
    private int bitCount = 0;

    JpegBitWriter(final ByteArrayOutputStream output) {
      this.output = output;
    }

    void write(final int value, final int length) {
      for (int bit = length - 1; bit >= 0; bit--) {
        current = (current << 1) | ((value >>> bit) & 1);
        bitCount++;
        if (bitCount == 8) {
          emitByte(current);
          current = 0;
          bitCount = 0;
        }
      }
    }

    void writeMagnitude(final int value, final int length) {
      if (length == 0) return;
      final int encoded = value >= 0 ? value : (value - 1) & ((1 << length) - 1);
      write(encoded, length);
    }

    void finish() {
      if (bitCount > 0) {
        final int padding = 8 - bitCount;
        write((1 << padding) - 1, padding);
      }
    }

    private void emitByte(final int value) {
      output.write(value & 0xFF);
      if ((value & 0xFF) == 0xFF) {
        output.write(0x00);
      }
    }
  }
}

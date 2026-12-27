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
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Writes minimal 8-bit RGB PNG files for PNG decoding examples and tests. */
public final class PngWriter {

  private PngWriter() {}

  public static byte[] writeRgb(
      final int width, final int height, final int[] rgb, final int[] rowFilters) {
    if (width <= 0 || height <= 0 || rgb == null || rgb.length != width * height) {
      throw new IllegalArgumentException("Invalid RGB image dimensions.");
    }
    final ByteArrayOutputStream png = new ByteArrayOutputStream();
    png.write(0x89);
    png.write('P');
    png.write('N');
    png.write('G');
    png.write(0x0D);
    png.write(0x0A);
    png.write(0x1A);
    png.write(0x0A);

    final ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
    writeInt(ihdr, width);
    writeInt(ihdr, height);
    ihdr.write(8);
    ihdr.write(2);
    ihdr.write(0);
    ihdr.write(0);
    ihdr.write(0);
    writeChunk(png, "IHDR", ihdr.toByteArray());

    final byte[] raw = new byte[height * (1 + width * 3)];
    int rawPosition = 0;
    for (int y = 0; y < height; y++) {
      final int filter = rowFilters == null ? 0 : rowFilters[y % rowFilters.length];
      raw[rawPosition++] = (byte) filter;
      for (int x = 0; x < width; x++) {
        final int pixel = rgb[y * width + x];
        final int r = (pixel >>> 16) & 0xFF;
        final int g = (pixel >>> 8) & 0xFF;
        final int b = pixel & 0xFF;
        final int leftR = x > 0 ? (rgb[y * width + x - 1] >>> 16) & 0xFF : 0;
        final int leftG = x > 0 ? (rgb[y * width + x - 1] >>> 8) & 0xFF : 0;
        final int leftB = x > 0 ? rgb[y * width + x - 1] & 0xFF : 0;
        final int upR = y > 0 ? (rgb[(y - 1) * width + x] >>> 16) & 0xFF : 0;
        final int upG = y > 0 ? (rgb[(y - 1) * width + x] >>> 8) & 0xFF : 0;
        final int upB = y > 0 ? rgb[(y - 1) * width + x] & 0xFF : 0;
        final int upLeftR = (x > 0 && y > 0) ? (rgb[(y - 1) * width + x - 1] >>> 16) & 0xFF : 0;
        final int upLeftG = (x > 0 && y > 0) ? (rgb[(y - 1) * width + x - 1] >>> 8) & 0xFF : 0;
        final int upLeftB = (x > 0 && y > 0) ? rgb[(y - 1) * width + x - 1] & 0xFF : 0;
        raw[rawPosition++] = (byte) filterByte(filter, r, leftR, upR, upLeftR);
        raw[rawPosition++] = (byte) filterByte(filter, g, leftG, upG, upLeftG);
        raw[rawPosition++] = (byte) filterByte(filter, b, leftB, upB, upLeftB);
      }
    }
    final byte[] compressed = deflate(raw);
    writeChunk(png, "IDAT", compressed);
    writeChunk(png, "IEND", new byte[0]);
    return png.toByteArray();
  }

  private static int filterByte(
      final int filter, final int value, final int left, final int up, final int upLeft) {
    switch (filter) {
      case 0:
        return value;
      case 1:
        return value - left;
      case 2:
        return value - up;
      case 3:
        return value - ((left + up) >>> 1);
      case 4:
        return value - paeth(left, up, upLeft);
      default:
        throw new IllegalArgumentException("Unsupported PNG filter: " + filter);
    }
  }

  private static int paeth(final int left, final int up, final int upLeft) {
    final int estimate = left + up - upLeft;
    final int leftDistance = Math.abs(estimate - left);
    final int upDistance = Math.abs(estimate - up);
    final int upLeftDistance = Math.abs(estimate - upLeft);
    if (leftDistance <= upDistance && leftDistance <= upLeftDistance) return left;
    if (upDistance <= upLeftDistance) return up;
    return upLeft;
  }

  private static byte[] deflate(final byte[] data) {
    final Deflater deflater = new Deflater();
    deflater.setInput(data);
    deflater.finish();
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final byte[] buffer = new byte[256];
    while (!deflater.finished()) {
      final int count = deflater.deflate(buffer);
      output.write(buffer, 0, count);
    }
    deflater.end();
    return output.toByteArray();
  }

  private static void writeChunk(
      final ByteArrayOutputStream png, final String type, final byte[] data) {
    writeInt(png, data.length);
    final byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    png.write(typeBytes, 0, typeBytes.length);
    png.write(data, 0, data.length);
    final CRC32 crc = new CRC32();
    crc.update(typeBytes);
    crc.update(data);
    writeInt(png, (int) crc.getValue());
  }

  private static void writeInt(final ByteArrayOutputStream output, final int value) {
    output.write((value >>> 24) & 0xFF);
    output.write((value >>> 16) & 0xFF);
    output.write((value >>> 8) & 0xFF);
    output.write(value & 0xFF);
  }
}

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
import java.util.zip.Inflater;

/** Minimal real PNG decoder for non-interlaced 8-bit grayscale, RGB and RGBA images. */
public final class PngDecoder {

  public static final class Image {
    public final int width;
    public final int height;
    public final int[] argb;

    Image(final int width, final int height, final int[] argb) {
      this.width = width;
      this.height = height;
      this.argb = argb;
    }
  }

  private PngDecoder() {}

  public static Image decode(final byte[] png) {
    if (png == null || png.length < 8) {
      throw new IllegalArgumentException("PNG data is too short.");
    }
    final byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    for (int index = 0; index < signature.length; index++) {
      if (png[index] != signature[index]) {
        throw new IllegalArgumentException("Invalid PNG signature.");
      }
    }
    int width = 0;
    int height = 0;
    int colorType = -1;
    final ByteArrayOutputStream idat = new ByteArrayOutputStream();
    int position = 8;
    while (position + 12 <= png.length) {
      final int length = readInt(png, position);
      if (length < 0 || position + 12L + length > png.length) {
        throw new IllegalArgumentException("PNG chunk length out of range.");
      }
      final String type =
          new String(png, position + 4, 4, java.nio.charset.StandardCharsets.US_ASCII);
      final int dataStart = position + 8;
      if (type.equals("IHDR")) {
        if (length != 13) throw new IllegalArgumentException("Invalid IHDR length.");
        width = readInt(png, dataStart);
        height = readInt(png, dataStart + 4);
        final int bitDepth = png[dataStart + 8] & 0xFF;
        colorType = png[dataStart + 9] & 0xFF;
        final int compression = png[dataStart + 10] & 0xFF;
        final int filter = png[dataStart + 11] & 0xFF;
        final int interlace = png[dataStart + 12] & 0xFF;
        if (width <= 0
            || height <= 0
            || bitDepth != 8
            || compression != 0
            || filter != 0
            || interlace != 0) {
          throw new IllegalArgumentException("Unsupported PNG header.");
        }
        if (colorType != 0 && colorType != 2 && colorType != 6) {
          throw new IllegalArgumentException("Unsupported PNG color type: " + colorType);
        }
      } else if (type.equals("IDAT")) {
        idat.write(png, dataStart, length);
      } else if (type.equals("IEND")) {
        break;
      }
      final CRC32 crc = new CRC32();
      crc.update(png, position + 4, 4 + length);
      if ((int) crc.getValue() != readInt(png, dataStart + length)) {
        throw new IllegalArgumentException("PNG chunk CRC mismatch.");
      }
      position += 12 + length;
    }
    if (width == 0 || height == 0) throw new IllegalArgumentException("PNG missing IHDR.");
    final int channels = colorType == 0 ? 1 : colorType == 2 ? 3 : 4;
    final int scanlineBytes = width * channels;
    final byte[] inflated = inflate(idat.toByteArray(), height * (scanlineBytes + 1));
    final byte[] pixels = new byte[height * scanlineBytes];
    for (int y = 0; y < height; y++) {
      final int source = y * (scanlineBytes + 1);
      final int filter = inflated[source] & 0xFF;
      final int rowStart = y * scanlineBytes;
      for (int x = 0; x < scanlineBytes; x++) {
        final int value = inflated[source + 1 + x] & 0xFF;
        final int left = x >= channels ? pixels[rowStart + x - channels] & 0xFF : 0;
        final int up = y > 0 ? pixels[rowStart - scanlineBytes + x] & 0xFF : 0;
        final int upLeft =
            (x >= channels && y > 0) ? pixels[rowStart - scanlineBytes + x - channels] & 0xFF : 0;
        pixels[rowStart + x] = (byte) (value + unfilter(filter, left, up, upLeft));
      }
    }
    final int[] argb = new int[width * height];
    for (int index = 0; index < argb.length; index++) {
      if (channels == 1) {
        final int gray = pixels[index] & 0xFF;
        argb[index] = 0xFF000000 | (gray << 16) | (gray << 8) | gray;
      } else if (channels == 3) {
        final int p = index * 3;
        argb[index] =
            0xFF000000
                | ((pixels[p] & 0xFF) << 16)
                | ((pixels[p + 1] & 0xFF) << 8)
                | (pixels[p + 2] & 0xFF);
      } else {
        final int p = index * 4;
        argb[index] =
            ((pixels[p + 3] & 0xFF) << 24)
                | ((pixels[p] & 0xFF) << 16)
                | ((pixels[p + 1] & 0xFF) << 8)
                | (pixels[p + 2] & 0xFF);
      }
    }
    return new Image(width, height, argb);
  }

  private static int unfilter(final int filter, final int left, final int up, final int upLeft) {
    switch (filter) {
      case 0:
        return 0;
      case 1:
        return left;
      case 2:
        return up;
      case 3:
        return (left + up) >>> 1;
      case 4:
        return paeth(left, up, upLeft);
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

  private static byte[] inflate(final byte[] compressed, final int expectedSize) {
    final Inflater inflater = new Inflater();
    inflater.setInput(compressed);
    final ByteArrayOutputStream output = new ByteArrayOutputStream(expectedSize);
    final byte[] buffer = new byte[512];
    try {
      while (!inflater.finished()) {
        final int count = inflater.inflate(buffer);
        if (count == 0 && inflater.needsInput()) {
          throw new IllegalArgumentException("PNG IDAT stream truncated.");
        }
        output.write(buffer, 0, count);
      }
    } catch (final java.util.zip.DataFormatException exception) {
      throw new IllegalArgumentException("Invalid PNG DEFLATE stream.", exception);
    } finally {
      inflater.end();
    }
    final byte[] result = output.toByteArray();
    if (result.length != expectedSize) {
      throw new IllegalArgumentException("PNG inflated size mismatch.");
    }
    return result;
  }

  private static int readInt(final byte[] data, final int offset) {
    return ((data[offset] & 0xFF) << 24)
        | ((data[offset + 1] & 0xFF) << 16)
        | ((data[offset + 2] & 0xFF) << 8)
        | (data[offset + 3] & 0xFF);
  }
}

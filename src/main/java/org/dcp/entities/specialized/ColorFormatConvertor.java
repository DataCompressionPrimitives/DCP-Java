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
package org.dcp.entities.specialized;

/** RGB/YUV colour format conversions for packed 8-bit RGB byte arrays. */
public final class ColorFormatConvertor {

  private ColorFormatConvertor() {}

  private static byte clamp(int value) {
    if (value < 0) return 0;
    if (value > 255) return (byte) 255;
    return (byte) value;
  }

  public static byte[] rgbToYcbcr(final byte[] rgb) {
    if (rgb == null || rgb.length % 3 != 0) {
      throw new IllegalArgumentException("RGB data length must be a multiple of 3.");
    }
    final byte[] result = new byte[rgb.length];
    for (int index = 0; index < rgb.length; index += 3) {
      final int red = rgb[index] & 0xFF;
      final int green = rgb[index + 1] & 0xFF;
      final int blue = rgb[index + 2] & 0xFF;
      final double y = 0.299 * red + 0.587 * green + 0.114 * blue;
      final double cb = 128.0 - 0.168736 * red - 0.331264 * green + 0.5 * blue;
      final double cr = 128.0 + 0.5 * red - 0.418688 * green - 0.081312 * blue;
      result[index] = clamp((int) Math.round(y));
      result[index + 1] = clamp((int) Math.round(cb));
      result[index + 2] = clamp((int) Math.round(cr));
    }
    return result;
  }

  public static byte[] ycbcrToRgb(final byte[] ycbcr) {
    if (ycbcr == null || ycbcr.length % 3 != 0) {
      throw new IllegalArgumentException("YCbCr data length must be a multiple of 3.");
    }
    final byte[] result = new byte[ycbcr.length];
    for (int index = 0; index < ycbcr.length; index += 3) {
      final double y = ycbcr[index] & 0xFF;
      final double cb = (ycbcr[index + 1] & 0xFF) - 128.0;
      final double cr = (ycbcr[index + 2] & 0xFF) - 128.0;
      final double red = y + 1.402 * cr;
      final double green = y - 0.344136 * cb - 0.714136 * cr;
      final double blue = y + 1.772 * cb;
      result[index] = clamp((int) Math.round(red));
      result[index + 1] = clamp((int) Math.round(green));
      result[index + 2] = clamp((int) Math.round(blue));
    }
    return result;
  }

  public static byte[] rgbToGrayscale(final byte[] rgb) {
    if (rgb == null || rgb.length % 3 != 0) {
      throw new IllegalArgumentException("RGB data length must be a multiple of 3.");
    }
    final byte[] gray = new byte[rgb.length / 3];
    for (int pixel = 0; pixel < gray.length; pixel++) {
      final int red = rgb[pixel * 3] & 0xFF;
      final int green = rgb[pixel * 3 + 1] & 0xFF;
      final int blue = rgb[pixel * 3 + 2] & 0xFF;
      gray[pixel] = clamp((int) Math.round(0.299 * red + 0.587 * green + 0.114 * blue));
    }
    return gray;
  }
}

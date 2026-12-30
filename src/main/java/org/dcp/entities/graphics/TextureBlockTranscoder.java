/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.graphics;

/**
 * Intermediate block-texture endpoint/selector representation with transcoding headers for BC7,
 * ASTC and ETC2-style consumers.
 *
 * <p>The intermediate representation stores two RGB565 endpoints and sixteen 2-bit selectors. The
 * transcoded payload carries a format tag followed by the endpoints and packed selectors; this is
 * an educational interchange format, not a full hardware-specific block encoder.
 */
public final class TextureBlockTranscoder {

  /** Target texture block family. */
  public enum Format {
    BC7(1),
    ASTC(2),
    ETC2(3);

    final int tag;

    Format(final int tag) {
      this.tag = tag;
    }
  }

  private final int endpoint0;
  private final int endpoint1;
  private final int[] selectors;

  public TextureBlockTranscoder(final int endpoint0, final int endpoint1, final int[] selectors) {
    if ((endpoint0 & ~0xFFFF) != 0 || (endpoint1 & ~0xFFFF) != 0) {
      throw new IllegalArgumentException("RGB565 endpoints must fit in 16 bits.");
    }
    if (selectors == null || selectors.length != 16) {
      throw new IllegalArgumentException("Texture block requires 16 selectors.");
    }
    this.selectors = selectors.clone();
    for (final int selector : this.selectors) {
      if (selector < 0 || selector > 3) {
        throw new IllegalArgumentException("Selectors must be in range 0-3.");
      }
    }
    this.endpoint0 = endpoint0;
    this.endpoint1 = endpoint1;
  }

  public int endpoint0() {
    return endpoint0;
  }

  public int endpoint1() {
    return endpoint1;
  }

  public int[] selectors() {
    return selectors.clone();
  }

  public byte[] transcode(final Format format) {
    if (format == null) throw new IllegalArgumentException("Format must not be null.");
    final byte[] payload = new byte[9];
    payload[0] = (byte) format.tag;
    payload[1] = (byte) ((endpoint0 >>> 8) & 0xFF);
    payload[2] = (byte) (endpoint0 & 0xFF);
    payload[3] = (byte) ((endpoint1 >>> 8) & 0xFF);
    payload[4] = (byte) (endpoint1 & 0xFF);
    int packed = 0;
    for (int index = 0; index < 16; index++) packed |= selectors[index] << (index * 2);
    payload[5] = (byte) ((packed >>> 24) & 0xFF);
    payload[6] = (byte) ((packed >>> 16) & 0xFF);
    payload[7] = (byte) ((packed >>> 8) & 0xFF);
    payload[8] = (byte) (packed & 0xFF);
    return payload;
  }

  public static TextureBlockTranscoder fromTranscoded(final byte[] payload) {
    if (payload == null || payload.length != 9) {
      throw new IllegalArgumentException("Transcoded texture block must contain 9 bytes.");
    }
    final int tag = payload[0] & 0xFF;
    if (tag < 1 || tag > 3) {
      throw new IllegalArgumentException("Unknown texture block format tag: " + tag);
    }
    final int e0 = ((payload[1] & 0xFF) << 8) | (payload[2] & 0xFF);
    final int e1 = ((payload[3] & 0xFF) << 8) | (payload[4] & 0xFF);
    final int packed =
        ((payload[5] & 0xFF) << 24)
            | ((payload[6] & 0xFF) << 16)
            | ((payload[7] & 0xFF) << 8)
            | (payload[8] & 0xFF);
    final int[] selectors = new int[16];
    for (int index = 0; index < 16; index++) selectors[index] = (packed >>> (index * 2)) & 3;
    return new TextureBlockTranscoder(e0, e1, selectors);
  }
}

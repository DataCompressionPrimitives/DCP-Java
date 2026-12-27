/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.examples.PublicDatasetSupport;
import org.junit.Test;

public class Mp3AudioTest {

  @Test
  public void testMp3StyleAudioEncodingRoundTrip() {
    final short[] original = Mp3AudioExample.sampleAudio(8000, 576 * 4);
    final byte[] encoded = Mp3AudioExample.encode(original);
    final short[] decoded = Mp3AudioExample.decode(encoded);
    assertEquals(original.length, decoded.length);
    final double snr = Mp3AudioExample.snr(original, decoded);
    assertTrue("Audio SNR too low: " + snr, snr > 20.0);
    assertTrue("Expected compression over raw PCM", encoded.length < original.length * 2);
  }

  @Test
  public void testMp3StyleAudioOnPublicSpeechCommandsWav() throws Exception {
    final short[] original =
        readMonoWav(PublicDatasetSupport.readResource("/public/speech-commands/bed.wav"));
    assertTrue(original.length > 1000);
    final byte[] encoded = Mp3AudioExample.encode(original);
    final short[] decoded = Mp3AudioExample.decode(encoded);
    assertEquals(original.length, decoded.length);
    final double snr = Mp3AudioExample.snr(original, decoded);
    assertTrue("Public WAV audio SNR too low: " + snr, snr > 15.0);
    assertTrue("Expected compression over raw PCM", encoded.length < original.length * 2);
  }

  private static short[] readMonoWav(final byte[] wav) {
    if (wav == null
        || wav.length < 12
        || wav[0] != 'R'
        || wav[1] != 'I'
        || wav[2] != 'F'
        || wav[3] != 'F') {
      throw new IllegalArgumentException("Invalid WAV header.");
    }
    int position = 12;
    int channels = 1;
    int bitsPerSample = 16;
    int dataStart = -1;
    int dataLength = 0;
    while (position + 8 <= wav.length) {
      final String id = new String(wav, position, 4, java.nio.charset.StandardCharsets.US_ASCII);
      final int size = readIntLE(wav, position + 4);
      final int body = position + 8;
      if (id.equals("fmt ")) {
        channels = readShortLE(wav, body + 2);
        bitsPerSample = readShortLE(wav, body + 14);
      } else if (id.equals("data")) {
        dataStart = body;
        dataLength = Math.min(size, wav.length - body);
        break;
      }
      position = body + size + (size & 1);
    }
    if (dataStart < 0 || (bitsPerSample != 8 && bitsPerSample != 16)) {
      throw new IllegalArgumentException("Unsupported WAV format.");
    }
    final int bytesPerSample = bitsPerSample / 8;
    final int frameBytes = bytesPerSample * channels;
    final int sampleCount = dataLength / frameBytes;
    final short[] result = new short[sampleCount];
    for (int index = 0; index < sampleCount; index++) {
      int mixed = 0;
      for (int channel = 0; channel < channels; channel++) {
        final int offset = dataStart + index * frameBytes + channel * bytesPerSample;
        if (bitsPerSample == 16) {
          mixed += (short) ((wav[offset] & 0xFF) | (wav[offset + 1] << 8));
        } else {
          mixed += (wav[offset] & 0xFF) - 128;
        }
      }
      result[index] = (short) (mixed / channels);
    }
    return result;
  }

  private static int readIntLE(final byte[] data, final int offset) {
    return (data[offset] & 0xFF)
        | ((data[offset + 1] & 0xFF) << 8)
        | ((data[offset + 2] & 0xFF) << 16)
        | ((data[offset + 3] & 0xFF) << 24);
  }

  private static int readShortLE(final byte[] data, final int offset) {
    return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
  }
}

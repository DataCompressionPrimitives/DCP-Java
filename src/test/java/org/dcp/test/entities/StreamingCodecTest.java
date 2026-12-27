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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.AcbCodec;
import org.dcp.entities.codes.AnsCodec;
import org.dcp.entities.codes.ArithmeticCodec;
import org.dcp.entities.codes.BpeCodec;
import org.dcp.entities.codes.BrotliCodec;
import org.dcp.entities.codes.BurrowsWheelerCodec;
import org.dcp.entities.codes.CabacCodec;
import org.dcp.entities.codes.CtwCodec;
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
import org.dcp.entities.symbol.MorseCodec;
import org.dcp.entities.symbol.SmazCodec;
import org.dcp.entities.symbol.VariableNameCodec;
import org.dcp.entities.symbol.VaricodeCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.junit.Test;

public class StreamingCodecTest {

  private static byte[] encodeStream(final BitStreamCodec<Integer> codec, final byte[] input) {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream = new ChannelBitOutputStream(Channels.newChannel(output));
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(input)));
    codec.encodeTo(bitOutputStream, bitInputStream, input.length);
    bitOutputStream.flushBits();
    return output.toByteArray();
  }

  private static byte[] decodeStream(
      final BitStreamCodec<Integer> codec, final byte[] encoded, final int lengthHint) {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream = new ChannelBitOutputStream(Channels.newChannel(output));
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    codec.decodeFrom(bitInputStream, bitOutputStream, lengthHint);
    bitOutputStream.flushBits();
    return output.toByteArray();
  }

  @Test
  public void testRunLengthStreaming() {
    final byte[] input = "aaaaabbbccd".getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = encodeStream(new RunLengthCodec(), input);
    assertArrayEquals(RunLengthCodec.encode(input), encoded);
    assertArrayEquals(input, decodeStream(new RunLengthCodec(), encoded, input.length));
  }

  @Test
  public void testMoveToFrontStreaming() {
    final byte[] input = "banana banana".getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = encodeStream(new MoveToFrontCodec(), input);
    assertArrayEquals(MoveToFrontCodec.encode(input), encoded);
    assertArrayEquals(input, decodeStream(new MoveToFrontCodec(), encoded, input.length));
  }

  @Test
  public void testVaricodeStreaming() {
    final byte[] input = "Streaming Varicode".getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = encodeStream(new VaricodeCodec(), input);
    assertTrue(encoded.length > 0);
    assertArrayEquals(input, decodeStream(new VaricodeCodec(), encoded, input.length));
  }

  @Test
  public void testMorseStreaming() {
    final byte[] input = "SOS 73".getBytes(StandardCharsets.US_ASCII);
    final byte[] encoded = encodeStream(new MorseCodec(), input);
    assertTrue(encoded.length > 0);
    assertArrayEquals(input, decodeStream(new MorseCodec(), encoded, input.length));
  }

  @Test
  public void testAllBlockCodecsStreaming() {
    final byte[] input =
        "Stream all codecs with hints and shared primitives. ".getBytes(StandardCharsets.UTF_8);
    final BitStreamCodec<Integer>[] codecs =
        new BitStreamCodec[] {
          new AcbCodec(),
          new AnsCodec(),
          new ArithmeticCodec(),
          new BpeCodec(),
          new BrotliCodec(),
          new BurrowsWheelerCodec(),
          new CabacCodec(),
          new CtwCodec(),
          new DmcCodec(),
          new HuffmanCodec(),
          new LzCodec(),
          new MoveToFrontCodec(),
          new NgramCodec(),
          new PpmCodec(),
          new RangeCodec(),
          new RunLengthCodec(),
          new ShannonFanoCodec(),
          new SnappyCodec(),
          new TunstallCodec(),
          new ZstandardCodec(),
          new SmazCodec(),
          new VariableNameCodec()
        };
    for (final BitStreamCodec<Integer> codec : codecs) {
      final byte[] encoded = encodeStream(codec, input);
      assertArrayEquals(
          codec.getClass().getSimpleName(), input, decodeStream(codec, encoded, input.length));
    }
  }
}

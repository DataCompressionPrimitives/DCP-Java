/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.transform;

import static org.dcp.test.TestAssertions.expectIllegal;

import java.util.Arrays;
import java.util.Collections;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.transform.BitStreamTransform;
import org.dcp.entities.transform.TransformGraphCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.test.entities.codes.CodecTestSupport;
import org.junit.Test;

public class TransformGraphCodecTest {

  private static final class XorTransform implements BitStreamTransform<Long> {
    private final int key;

    XorTransform(final int key) {
      this.key = key;
    }

    @Override
    public void forward(final BitOutputStream out, final BitInputStream in, final Long hint) {
      final long length = checkedHint(hint);
      for (long index = 0; index < length; index++) {
        out.writeByte((in.readByte() ^ key) & 0xFF);
      }
    }

    @Override
    public void inverse(final BitOutputStream out, final BitInputStream in, final Long hint) {
      forward(out, in, hint);
    }
  }

  private static long checkedHint(final Long hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Hint must be non-negative.");
    }
    return hint;
  }

  @Test
  public void testSelfDescribingGraphRoundTrip() {
    final TransformGraphCodec.Node<Long> first =
        new TransformGraphCodec.Node<>("xor-5a", new XorTransform(0x5A));
    final TransformGraphCodec.Node<Long> second =
        new TransformGraphCodec.Node<>("xor-11", new XorTransform(0x11));
    final TransformGraphCodec<Long> encoder =
        new TransformGraphCodec<>(new RangeCodec(), Arrays.asList(first, second));
    // Decoder registry order differs from the encoded graph order.
    final TransformGraphCodec<Long> decoder =
        new TransformGraphCodec<>(new RangeCodec(), Arrays.asList(second, first));
    for (final byte[] input :
        new byte[][] {
          new byte[0],
          new byte[] {9},
          new byte[] {0, 0, 0, 0, 0},
          new byte[] {1, 2, 3, 4, 5, 1, 2, 3, 4, 5}
        }) {
      final byte[] encoded = CodecTestSupport.encode(encoder, input);
      CodecTestSupport.assertLosslessRoundTrip(decoder, input);
      org.junit.Assert.assertArrayEquals(
          input, CodecTestSupport.decode(decoder, encoded, input.length));
    }
    org.junit.Assert.assertEquals(2, encoder.nodeCount());
  }

  @Test
  public void testZeroNodeGraph() {
    final TransformGraphCodec<Long> graph =
        new TransformGraphCodec<>(new RangeCodec(), Collections.emptyList());
    CodecTestSupport.assertLosslessRoundTrip(graph, new byte[] {1, 2, 3, 2, 1});
    org.junit.Assert.assertEquals(0, graph.nodeCount());
  }

  @Test
  public void testUnknownNodeAndCorruptHeader() {
    final TransformGraphCodec.Node<Long> first =
        new TransformGraphCodec.Node<>("a", new XorTransform(1));
    final TransformGraphCodec.Node<Long> second =
        new TransformGraphCodec.Node<>("b", new XorTransform(2));
    final TransformGraphCodec<Long> encoder =
        new TransformGraphCodec<>(new RangeCodec(), Arrays.asList(first, second));
    final TransformGraphCodec<Long> unknownDecoder =
        new TransformGraphCodec<>(new RangeCodec(), Collections.singletonList(first));
    final byte[] input = {4, 4, 4, 4};
    final byte[] encoded = CodecTestSupport.encode(encoder, input);
    expectIllegal(() -> CodecTestSupport.decode(unknownDecoder, encoded, input.length));
    final byte[] badMagic = encoded.clone();
    badMagic[0] ^= 1;
    expectIllegal(() -> CodecTestSupport.decode(encoder, badMagic, input.length));
    final byte[] badVersion = encoded.clone();
    badVersion[4] = 2;
    expectIllegal(() -> CodecTestSupport.decode(encoder, badVersion, input.length));
    expectIllegal(() -> CodecTestSupport.decode(encoder, Arrays.copyOf(encoded, 3), input.length));
  }

  @Test
  public void testValidation() {
    final TransformGraphCodec.Node<Long> node =
        new TransformGraphCodec.Node<>("a", new XorTransform(1));
    expectIllegal(() -> new TransformGraphCodec<Long>(null, Collections.singletonList(node)));
    expectIllegal(() -> new TransformGraphCodec<Long>(new RangeCodec(), null));
    expectIllegal(() -> new TransformGraphCodec<Long>(new RangeCodec(), Arrays.asList(node, null)));
    expectIllegal(() -> new TransformGraphCodec<Long>(new RangeCodec(), Arrays.asList(node, node)));
    expectIllegal(() -> new TransformGraphCodec.Node<Long>(null, new XorTransform(1)));
    expectIllegal(() -> new TransformGraphCodec.Node<Long>("", new XorTransform(1)));
    expectIllegal(() -> new TransformGraphCodec.Node<Long>("a", null));
    final TransformGraphCodec<Long> graph =
        new TransformGraphCodec<>(new RangeCodec(), Collections.singletonList(node));
    expectIllegal(
        () -> graph.encodeTo(null, new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), 0L));
    expectIllegal(() -> graph.encodeTo(new org.dcp.io.impl.ByteArrayBitOutputStream(), null, 0L));
    expectIllegal(() -> graph.decodeFrom(null, new org.dcp.io.impl.ByteArrayBitOutputStream(), 0L));
    expectIllegal(
        () -> graph.decodeFrom(new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), null, 0L));
  }
}

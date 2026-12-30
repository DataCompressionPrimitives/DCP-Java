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
import static org.junit.Assert.fail;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.codes.ZstandardCodec;
import org.dcp.entities.transform.BitStreamTransform;
import org.dcp.entities.transform.ChainedBitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.test.entities.codes.CodecTestSupport;
import org.junit.Test;

public class TransformCompositionTest {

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

  private static final class AddTransform implements BitStreamTransform<Long> {
    private final int key;

    AddTransform(final int key) {
      this.key = key;
    }

    @Override
    public void forward(final BitOutputStream out, final BitInputStream in, final Long hint) {
      final long length = checkedHint(hint);
      for (long index = 0; index < length; index++) {
        out.writeByte((in.readByte() + key) & 0xFF);
      }
    }

    @Override
    public void inverse(final BitOutputStream out, final BitInputStream in, final Long hint) {
      final long length = checkedHint(hint);
      for (long index = 0; index < length; index++) {
        out.writeByte((in.readByte() - key) & 0xFF);
      }
    }
  }

  private static long checkedHint(final Long hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Transform hint must be non-negative.");
    }
    return hint;
  }

  private static byte[][] sampleInputs() {
    final byte[] skewed = new byte[257];
    for (int index = 0; index < skewed.length; index++) {
      skewed[index] = (byte) (index % 9 == 0 ? 1 : 0);
    }
    final byte[] uniform = new byte[256];
    for (int index = 0; index < uniform.length; index++) {
      uniform[index] = (byte) index;
    }
    return new byte[][] {new byte[0], new byte[] {42}, new byte[] {0, 0, 0, 0}, skewed, uniform};
  }

  @Test
  public void testZeroStageChainDelegatesDirectly() {
    final ChainedBitStreamCodec<Long> chain = new ChainedBitStreamCodec<>(new RangeCodec());
    for (final byte[] input : sampleInputs()) {
      CodecTestSupport.assertLosslessRoundTrip(chain, input);
    }
    if (chain.stageCount() != 0) {
      fail("Expected zero stages.");
    }
  }

  @Test
  public void testMultiStageRoundTrip() {
    final ChainedBitStreamCodec<Long> chain =
        new ChainedBitStreamCodec<>(new RangeCodec(), new XorTransform(0x5A), new AddTransform(3));
    if (chain.stageCount() != 2) {
      fail("Expected two stages.");
    }
    for (final byte[] input : sampleInputs()) {
      CodecTestSupport.assertLosslessRoundTrip(chain, input);
    }
  }

  @Test
  public void testChainWithSelfDescribingTerminalAndCorruptHeader() {
    final ChainedBitStreamCodec<Long> chain =
        new ChainedBitStreamCodec<>(new ZstandardCodec(), new XorTransform(0x11));
    final byte[] input = {0, 1, 2, 3, 3, 2, 1, 0, 7};
    final byte[] encoded = CodecTestSupport.encode(chain, input);
    CodecTestSupport.assertLosslessRoundTrip(chain, input);
    encoded[0] ^= 0x7F;
    expectIllegal(() -> CodecTestSupport.decode(chain, encoded, input.length));
  }

  @Test
  public void testChannelAndInputValidation() {
    final BitStreamCodec<Long> terminal = new RangeCodec();
    expectIllegal(() -> new ChainedBitStreamCodec<Long>(null, new XorTransform(1)));
    expectIllegal(
        () -> new ChainedBitStreamCodec<Long>(terminal, (BitStreamTransform<Long>[]) null));
    expectIllegal(() -> new ChainedBitStreamCodec<Long>(terminal, (BitStreamTransform<Long>) null));
    final ChainedBitStreamCodec<Long> chain =
        new ChainedBitStreamCodec<>(terminal, new XorTransform(7));
    expectIllegal(
        () -> chain.encodeTo(null, new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), 0L));
    expectIllegal(() -> chain.encodeTo(new org.dcp.io.impl.ByteArrayBitOutputStream(), null, 0L));
    expectIllegal(() -> chain.decodeFrom(null, new org.dcp.io.impl.ByteArrayBitOutputStream(), 0L));
    expectIllegal(
        () -> chain.decodeFrom(new org.dcp.io.impl.ByteArrayBitInputStream(new byte[0]), null, 0L));
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.dcp.test.TestAssertions.expectIllegalOrBounds;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.junit.Test;

public class CodecTestSupportContractTest {

  private static final class CopyCodec implements BitStreamCodec<Long> {
    @Override
    public void encodeTo(final BitOutputStream out, final BitInputStream in, final Long hint) {
      copy(out, in, hint);
    }

    @Override
    public void decodeFrom(final BitInputStream in, final BitOutputStream out, final Long hint) {
      copy(out, in, hint);
    }

    private static void copy(final BitOutputStream out, final BitInputStream in, final Long hint) {
      if (hint == null || hint < 0) {
        throw new IllegalArgumentException("Hint must be non-negative.");
      }
      for (long index = 0; index < hint; index++) {
        out.writeByte(in.readByte() & 0xFF);
      }
    }
  }

  @Test
  public void testLosslessAndTruncatedPrefixAssertions() {
    final CopyCodec codec = new CopyCodec();
    final byte[] input = {1, 2, 3, 4, 5};
    CodecTestSupport.assertLosslessRoundTrip(codec, input);
    CodecTestSupport.assertLosslessRoundTrip(codec, new byte[0], "empty");
    final byte[] encoded = CodecTestSupport.encode(codec, input);
    CodecTestSupport.assertTruncatedPrefixDecodable(codec, encoded, 3, new byte[] {1, 2, 3});
    CodecTestSupport.assertTruncatedPrefixDecodable(
        codec, encoded, 3, new byte[] {1, 2, 3}, "prefix");
    expectAssertion(
        () ->
            CodecTestSupport.assertTruncatedPrefixDecodable(
                codec, encoded, 3, new byte[] {9, 9, 9}));
    expectIllegalOrBounds(() -> CodecTestSupport.decodeTruncatedPrefix(codec, encoded, -1, 0));
    expectIllegalOrBounds(() -> CodecTestSupport.decodeTruncatedPrefix(codec, encoded, 6, 0));
    expectIllegalOrBounds(() -> CodecTestSupport.decodeTruncatedPrefix(codec, null, 0, 0));
    expectIllegalOrBounds(
        () -> CodecTestSupport.assertTruncatedPrefixDecodable(codec, encoded, 3, null));
  }

  @Test
  public void testMaxAbsoluteErrorAssertions() {
    CodecTestSupport.assertMaxAbsoluteError(
        new double[] {1.0, 2.0, Double.NaN}, new double[] {1.25, 1.75, Double.NaN}, 0.25);
    CodecTestSupport.assertMaxAbsoluteError(
        new float[] {1.0f, 2.0f, Float.NaN}, new float[] {1.25f, 1.75f, Float.NaN}, 0.25, "float");
    expectAssertion(
        () ->
            CodecTestSupport.assertMaxAbsoluteError(new double[] {1.0}, new double[] {1.26}, 0.25));
    expectAssertion(
        () ->
            CodecTestSupport.assertMaxAbsoluteError(
                new double[] {1.0}, new double[] {1.0, 2.0}, 0.25));
    expectAssertion(
        () ->
            CodecTestSupport.assertMaxAbsoluteError(new double[] {1.0}, new double[] {1.0}, -0.1));
    expectAssertion(
        () ->
            CodecTestSupport.assertMaxAbsoluteError(new float[] {1.0f}, new float[] {1.26f}, 0.25));
    expectAssertion(
        () ->
            CodecTestSupport.assertMaxAbsoluteError(new float[] {1.0f}, new float[] {1.0f}, -0.1));
  }

  private static void expectAssertion(final Runnable action) {
    try {
      action.run();
    } catch (final AssertionError expected) {
      assertTrue(expected.getMessage() == null || !expected.getMessage().isEmpty());
      return;
    }
    fail("Expected AssertionError.");
  }
}

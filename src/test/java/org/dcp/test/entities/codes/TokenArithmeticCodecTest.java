/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import org.dcp.entities.codes.TokenArithmeticCodec;
import org.junit.Test;

public class TokenArithmeticCodecTest {

  private static final class TableDistribution implements TokenArithmeticCodec.TokenDistribution {
    private final double[][] table;

    TableDistribution(final double[][] table) {
      this.table = table;
    }

    @Override
    public double probability(final long position, final int token) {
      return table[(int) position][token];
    }
  }

  @Test
  public void testUniformAndSkewedRoundTrip() {
    final byte[] tokens = {0, 1, 2, 3, 3, 3, 2, 0, 1, 3, 3, 0};
    final double[][] uniform = new double[tokens.length][4];
    for (final double[] row : uniform) Arrays.fill(row, 0.25);
    final TokenArithmeticCodec.Hint uniformHint =
        new TokenArithmeticCodec.Hint(tokens.length, 4, new TableDistribution(uniform));
    final byte[] uniformEncoded =
        CodecTestSupport.encode(new TokenArithmeticCodec(), tokens, uniformHint);
    assertArrayEquals(
        tokens, CodecTestSupport.decode(new TokenArithmeticCodec(), uniformEncoded, uniformHint));
    final double[][] skewed = new double[tokens.length][4];
    for (final double[] row : skewed) {
      row[0] = 0.05;
      row[1] = 0.05;
      row[2] = 0.2;
      row[3] = 0.7;
    }
    final TokenArithmeticCodec.Hint skewedHint =
        new TokenArithmeticCodec.Hint(tokens.length, 4, new TableDistribution(skewed));
    final byte[] skewedEncoded =
        CodecTestSupport.encode(new TokenArithmeticCodec(), tokens, skewedHint);
    assertArrayEquals(
        tokens, CodecTestSupport.decode(new TokenArithmeticCodec(), skewedEncoded, skewedHint));
    final TokenArithmeticCodec.Hint emptyHint =
        new TokenArithmeticCodec.Hint(0, 4, new TableDistribution(new double[0][4]));
    assertArrayEquals(
        new byte[0], CodecTestSupport.encode(new TokenArithmeticCodec(), new byte[0], emptyHint));
  }

  @Test
  public void testAdaptivePerPositionDistributionAndSingleAlphabet() {
    final byte[] tokens = {2, 0, 1, 2};
    final double[][] table = new double[tokens.length][3];
    table[0][2] = 1.0;
    table[1][0] = 0.8;
    table[1][1] = 0.2;
    table[1][2] = 0.0;
    table[2][1] = 0.9;
    table[2][0] = 0.1;
    table[2][2] = 0.0;
    table[3][2] = 1.0;
    final TokenArithmeticCodec.Hint hint =
        new TokenArithmeticCodec.Hint(tokens.length, 3, new TableDistribution(table));
    final byte[] encoded = CodecTestSupport.encode(new TokenArithmeticCodec(), tokens, hint);
    assertArrayEquals(tokens, CodecTestSupport.decode(new TokenArithmeticCodec(), encoded, hint));
    final byte[] single = {0, 0, 0, 0};
    final TokenArithmeticCodec.Hint singleHint =
        new TokenArithmeticCodec.Hint(
            single.length,
            1,
            new TokenArithmeticCodec.TokenDistribution() {
              @Override
              public double probability(final long position, final int token) {
                return 1.0;
              }
            });
    final byte[] singleEncoded =
        CodecTestSupport.encode(new TokenArithmeticCodec(), single, singleHint);
    assertArrayEquals(
        single, CodecTestSupport.decode(new TokenArithmeticCodec(), singleEncoded, singleHint));
  }

  @Test
  public void testInvalidDistributionsAndTruncation() {
    final byte[] tokens = {0, 1};
    final TokenArithmeticCodec codec = new TokenArithmeticCodec();
    expectIllegal(
        () -> new TokenArithmeticCodec.Hint(-1, 4, new TableDistribution(new double[1][4])));
    expectIllegal(
        () -> new TokenArithmeticCodec.Hint(1, 0, new TableDistribution(new double[1][1])));
    expectIllegal(
        () -> new TokenArithmeticCodec.Hint(1, 257, new TableDistribution(new double[1][1])));
    expectIllegal(() -> new TokenArithmeticCodec.Hint(1, 4, null));
    final double[][] zero = new double[2][2];
    final TokenArithmeticCodec.Hint zeroHint =
        new TokenArithmeticCodec.Hint(2, 2, new TableDistribution(zero));
    expectIllegal(() -> CodecTestSupport.encode(codec, tokens, zeroHint));
    final double[][] withZero = new double[2][2];
    withZero[0][0] = 1.0;
    withZero[1][0] = 1.0;
    final TokenArithmeticCodec.Hint zeroTokenHint =
        new TokenArithmeticCodec.Hint(2, 2, new TableDistribution(withZero));
    expectIllegal(() -> CodecTestSupport.encode(codec, tokens, zeroTokenHint));
    final double[][] invalid = new double[2][2];
    invalid[0][0] = Double.NaN;
    invalid[1][0] = 1.0;
    expectIllegal(
        () ->
            CodecTestSupport.encode(
                codec,
                tokens,
                new TokenArithmeticCodec.Hint(2, 2, new TableDistribution(invalid))));
    final double[][] valid = new double[2][2];
    for (final double[] row : valid) {
      row[0] = 0.5;
      row[1] = 0.5;
    }
    final TokenArithmeticCodec.Hint hint =
        new TokenArithmeticCodec.Hint(2, 2, new TableDistribution(valid));
    final byte[] encoded = CodecTestSupport.encode(codec, tokens, hint);
    expectIllegal(() -> CodecTestSupport.decode(codec, Arrays.copyOf(encoded, 1), hint));
    assertTrue(encoded.length > 0);
  }

  private static void expectIllegal(final Runnable action) {
    try {
      action.run();
    } catch (final IllegalArgumentException expected) {
      return;
    } catch (final IllegalStateException expected) {
      return;
    }
    fail("Expected arithmetic token coding rejection.");
  }
}

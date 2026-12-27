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
package org.dcp.test.entities.primitives;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.dcp.entities.primitives.AdaptiveRiceInteger;
import org.dcp.entities.primitives.ExponentialGolombInteger;
import org.dcp.entities.primitives.GammaGolombInteger;
import org.dcp.entities.primitives.GolombInteger;
import org.dcp.entities.primitives.RiceInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class GolombFamilyIntegerTest {

  private static String write(final org.dcp.entities.bit.BitStreamSerializable<?> value) {
    final BitOutputStream output = new MockBitOutputStream();
    value.writeTo(output);
    return output.toString();
  }

  private static long sizeOf(final org.dcp.entities.bit.BitStreamSerializable<?> value) {
    if (value instanceof GolombInteger) return ((GolombInteger) value).getSizeInBits();
    if (value instanceof GammaGolombInteger) return ((GammaGolombInteger) value).getSizeInBits();
    if (value instanceof ExponentialGolombInteger)
      return ((ExponentialGolombInteger) value).getSizeInBits();
    if (value instanceof RiceInteger) return ((RiceInteger) value).getSizeInBits();
    if (value instanceof AdaptiveRiceInteger) return ((AdaptiveRiceInteger) value).getSizeInBits();
    throw new IllegalArgumentException();
  }

  @Test
  public void testGolombWrite() {
    assertEquals("00", write(new GolombInteger(0, 3)));
    assertEquals("010", write(new GolombInteger(1, 3)));
    assertEquals("011", write(new GolombInteger(2, 3)));
    assertEquals("100", write(new GolombInteger(3, 3)));
    assertEquals("1010", write(new GolombInteger(4, 3)));
    assertEquals("1011", write(new GolombInteger(5, 3)));

    assertEquals("000", write(new GolombInteger(0, 4)));
    assertEquals("001", write(new GolombInteger(1, 4)));
    assertEquals("011", write(new GolombInteger(3, 4)));
    assertEquals("1000", write(new GolombInteger(4, 4)));
    assertEquals("111000", write(new GolombInteger(12, 4)));
  }

  @Test
  public void testGammaGolombWrite() {
    assertEquals("10", write(new GammaGolombInteger(0, 3)));
    assertEquals("110", write(new GammaGolombInteger(1, 3)));
    assertEquals("111", write(new GammaGolombInteger(2, 3)));
    assertEquals("0100", write(new GammaGolombInteger(3, 3)));
    assertEquals("01010", write(new GammaGolombInteger(4, 3)));
    assertEquals("01011", write(new GammaGolombInteger(5, 3)));
  }

  @Test
  public void testExponentialGolombWrite() {
    assertEquals("1", write(new ExponentialGolombInteger(0, 0)));
    assertEquals("010", write(new ExponentialGolombInteger(1, 0)));
    assertEquals("011", write(new ExponentialGolombInteger(2, 0)));

    assertEquals("10", write(new ExponentialGolombInteger(0, 1)));
    assertEquals("11", write(new ExponentialGolombInteger(1, 1)));
    assertEquals("0100", write(new ExponentialGolombInteger(2, 1)));
    assertEquals("0101", write(new ExponentialGolombInteger(3, 1)));
    assertEquals("0110", write(new ExponentialGolombInteger(4, 1)));
    assertEquals("001000", write(new ExponentialGolombInteger(6, 1)));
    assertEquals("001001", write(new ExponentialGolombInteger(7, 1)));
  }

  @Test
  public void testRiceWrite() {
    assertEquals("0", write(new RiceInteger(0, 0)));
    assertEquals("10", write(new RiceInteger(1, 0)));
    assertEquals("110", write(new RiceInteger(2, 0)));

    assertEquals("000", write(new RiceInteger(0, 2)));
    assertEquals("001", write(new RiceInteger(1, 2)));
    assertEquals("010", write(new RiceInteger(2, 2)));
    assertEquals("011", write(new RiceInteger(3, 2)));
    assertEquals("1000", write(new RiceInteger(4, 2)));
    assertEquals("1001", write(new RiceInteger(5, 2)));
    assertEquals("11000", write(new RiceInteger(8, 2)));
  }

  @Test
  public void testEquivalences() {
    for (long value = 0; value <= 2000; value++) {
      for (int parameter = 0; parameter <= 6; parameter++) {
        final long powerOfTwo = 1L << parameter;
        assertEquals(
            "Golomb(2^" + parameter + ") vs Rice(" + parameter + ") value " + value,
            write(new GolombInteger(value, powerOfTwo)),
            write(new RiceInteger(value, parameter)));
        assertEquals(
            "GammaGolomb(2^"
                + parameter
                + ") vs ExponentialGolomb("
                + parameter
                + ") value "
                + value,
            write(new GammaGolombInteger(value, powerOfTwo)),
            write(new ExponentialGolombInteger(value, parameter)));
      }
    }
  }

  @Test
  public void testRoundTripRange() {
    final long[] golombParameters = {1, 2, 3, 4, 5, 7, 8, 13, 32, 100};
    final int[] riceParameters = {0, 1, 2, 3, 4, 7, 13};
    for (long value = 0; value <= 1000; value++) {
      for (final long parameter : golombParameters) {
        final BitOutputStream golombOutput = new MockBitOutputStream();
        final GolombInteger golomb = new GolombInteger(value, parameter);
        golomb.writeTo(golombOutput);
        assertEquals(golomb.getSizeInBits(), golombOutput.toString().length());
        final GolombInteger golombDecoded =
            new GolombInteger(0, parameter)
                .readFrom(new MockBitInputStream(golombOutput.toString()));
        assertEquals(value, golombDecoded.value());

        final BitOutputStream gammaGolombOutput = new MockBitOutputStream();
        final GammaGolombInteger gammaGolomb = new GammaGolombInteger(value, parameter);
        gammaGolomb.writeTo(gammaGolombOutput);
        assertEquals(gammaGolomb.getSizeInBits(), gammaGolombOutput.toString().length());
        final GammaGolombInteger gammaDecoded =
            new GammaGolombInteger(0, parameter)
                .readFrom(new MockBitInputStream(gammaGolombOutput.toString()));
        assertEquals(value, gammaDecoded.value());
      }
      for (final int parameter : riceParameters) {
        final BitOutputStream riceOutput = new MockBitOutputStream();
        final RiceInteger rice = new RiceInteger(value, parameter);
        rice.writeTo(riceOutput);
        assertEquals(rice.getSizeInBits(), riceOutput.toString().length());
        final RiceInteger riceDecoded =
            new RiceInteger(0, parameter).readFrom(new MockBitInputStream(riceOutput.toString()));
        assertEquals(value, riceDecoded.value());

        final BitOutputStream expGolombOutput = new MockBitOutputStream();
        final ExponentialGolombInteger expGolomb = new ExponentialGolombInteger(value, parameter);
        expGolomb.writeTo(expGolombOutput);
        assertEquals(expGolomb.getSizeInBits(), expGolombOutput.toString().length());
        final ExponentialGolombInteger expGolombDecoded =
            new ExponentialGolombInteger(0, parameter)
                .readFrom(new MockBitInputStream(expGolombOutput.toString()));
        assertEquals(value, expGolombDecoded.value());
      }
    }
  }

  @Test
  public void testAdaptiveRiceSequence() {
    final long[] values = {0, 1, 2, 7, 8, 0, 0};
    final int[] expectedNextK = {0, 0, 0, 1, 1, 0, 0};
    final String[] expectedCodes = {"1", "010", "011", "0001000", "001010", "10", "1"};
    final BitOutputStream output = new MockBitOutputStream();
    int k = 0;
    for (int index = 0; index < values.length; index++) {
      AdaptiveRiceInteger encoded = new AdaptiveRiceInteger(values[index], k);
      encoded.writeTo(output);
      assertEquals(expectedCodes[index], write(encoded));
      assertEquals(encoded.getSizeInBits(), expectedCodes[index].length());
      k = encoded.getNextParameter();
      assertEquals(expectedNextK[index], k);
    }
    final StringBuilder expected = new StringBuilder();
    for (final String code : expectedCodes) {
      expected.append(code);
    }
    assertEquals(expected.toString(), output.toString());

    final BitInputStream input = new MockBitInputStream(output.toString());
    int decodeK = 0;
    for (int index = 0; index < values.length; index++) {
      final AdaptiveRiceInteger decoded = new AdaptiveRiceInteger(decodeK).readFrom(input);
      assertEquals(values[index], decoded.value());
      assertEquals(expectedNextK[index], decoded.getNextParameter());
      decodeK = decoded.getNextParameter();
    }
  }

  @Test
  public void testAdaptiveRiceRoundTrip() {
    final long[] values = {0, 1, 2, 3, 7, 8, 15, 16, 100, 1000, 0, 0, 0, 1, 5, 50000, 7, 7, 7, 0};
    final BitOutputStream output = new MockBitOutputStream();
    int k = 3;
    long totalEncodedSize = 0;
    for (final long value : values) {
      final AdaptiveRiceInteger encoded = new AdaptiveRiceInteger(value, k);
      encoded.writeTo(output);
      totalEncodedSize += encoded.getSizeInBits();
      k = encoded.getNextParameter();
    }
    assertEquals(totalEncodedSize, output.toString().length());
    final BitInputStream input = new MockBitInputStream(output.toString());
    int decodeK = 3;
    for (final long value : values) {
      final AdaptiveRiceInteger decoded = new AdaptiveRiceInteger(decodeK).readFrom(input);
      assertEquals(value, decoded.value());
      decodeK = decoded.getNextParameter();
    }
  }

  @Test
  public void testMaximumValues() {
    final BitOutputStream golombOutput = new MockBitOutputStream();
    new GolombInteger(Long.MAX_VALUE, Long.MAX_VALUE).writeTo(golombOutput);
    assertEquals(
        Long.MAX_VALUE,
        new GolombInteger(0, Long.MAX_VALUE)
            .readFrom(new MockBitInputStream(golombOutput.toString()))
            .value());

    final BitOutputStream gammaGolombOutput = new MockBitOutputStream();
    new GammaGolombInteger(Long.MAX_VALUE, Long.MAX_VALUE).writeTo(gammaGolombOutput);
    assertEquals(
        Long.MAX_VALUE,
        new GammaGolombInteger(0, Long.MAX_VALUE)
            .readFrom(new MockBitInputStream(gammaGolombOutput.toString()))
            .value());

    final BitOutputStream riceOutput = new MockBitOutputStream();
    final RiceInteger rice = new RiceInteger(Long.MAX_VALUE, 62);
    rice.writeTo(riceOutput);
    assertEquals(rice.getSizeInBits(), riceOutput.toString().length());
    assertEquals(
        Long.MAX_VALUE,
        new RiceInteger(0, 62).readFrom(new MockBitInputStream(riceOutput.toString())).value());

    final BitOutputStream rice63Output = new MockBitOutputStream();
    new RiceInteger(Long.MAX_VALUE, 63).writeTo(rice63Output);
    assertEquals(
        Long.MAX_VALUE,
        new RiceInteger(0, 63).readFrom(new MockBitInputStream(rice63Output.toString())).value());

    final BitOutputStream expOutput = new MockBitOutputStream();
    new ExponentialGolombInteger(Long.MAX_VALUE, 62).writeTo(expOutput);
    assertEquals(
        Long.MAX_VALUE,
        new ExponentialGolombInteger(0, 62)
            .readFrom(new MockBitInputStream(expOutput.toString()))
            .value());

    final BitOutputStream adaptiveOutput = new MockBitOutputStream();
    final AdaptiveRiceInteger adaptive = new AdaptiveRiceInteger(Long.MAX_VALUE, 62);
    adaptive.writeTo(adaptiveOutput);
    assertEquals(adaptive.getSizeInBits(), adaptiveOutput.toString().length());
    assertEquals(
        Long.MAX_VALUE,
        new AdaptiveRiceInteger(62)
            .readFrom(new MockBitInputStream(adaptiveOutput.toString()))
            .value());

    final long largeDivisor = (1L << 62) + 1;
    final long threshold = (1L << 62) - 1;
    for (final long value : new long[] {0, threshold - 1, threshold, largeDivisor - 1}) {
      final BitOutputStream output = new MockBitOutputStream();
      new GolombInteger(value, largeDivisor).writeTo(output);
      assertEquals(
          value,
          new GolombInteger(0, largeDivisor)
              .readFrom(new MockBitInputStream(output.toString()))
              .value());
    }
  }

  @Test
  public void testInvalidParameters() {
    try {
      new GolombInteger(0, 0);
      fail("m must be >= 1");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new GammaGolombInteger(0, 0);
      fail("m must be >= 1");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new RiceInteger(0, -1);
      fail("k must be >= 0");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new ExponentialGolombInteger(0, -1);
      fail("k must be >= 0");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new AdaptiveRiceInteger(0, -1);
      fail("k must be >= 0");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new GolombInteger(-1, 1);
      fail("negative values rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

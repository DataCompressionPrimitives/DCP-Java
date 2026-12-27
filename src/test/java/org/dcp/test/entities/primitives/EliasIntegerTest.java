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

import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.EliasDeltaInteger;
import org.dcp.entities.primitives.EliasGammaInteger;
import org.dcp.entities.primitives.EliasOmegaInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class EliasIntegerTest {

  private static void checkWrite(
      final BitStreamSerializable<?> value, final String expectedBitString) {
    final BitOutputStream output = new MockBitOutputStream();
    value.writeTo(output);
    assertEquals(expectedBitString, output.toString());
    assertEquals(expectedBitString.length(), sizeOf(value));
  }

  private static long sizeOf(final BitStreamSerializable<?> value) {
    if (value instanceof EliasGammaInteger) return ((EliasGammaInteger) value).getSizeInBits();
    if (value instanceof EliasDeltaInteger) return ((EliasDeltaInteger) value).getSizeInBits();
    if (value instanceof EliasOmegaInteger) return ((EliasOmegaInteger) value).getSizeInBits();
    throw new IllegalArgumentException();
  }

  private static void checkRoundTrip(
      final BitStreamSerializable<?> original,
      final BitStreamSerializable<?> reader,
      final long expectedValue) {
    final BitOutputStream output = new MockBitOutputStream();
    original.writeTo(output);
    final BitInputStream input = new MockBitInputStream(output.toString());
    final Object decoded = read(reader, input);
    assertEquals(expectedValue, ((Number) decoded).longValue());
  }

  private static Object read(final BitStreamSerializable<?> reader, final BitInputStream input) {
    if (reader instanceof EliasGammaInteger)
      return ((EliasGammaInteger) reader).readFrom(input).value();
    if (reader instanceof EliasDeltaInteger)
      return ((EliasDeltaInteger) reader).readFrom(input).value();
    if (reader instanceof EliasOmegaInteger)
      return ((EliasOmegaInteger) reader).readFrom(input).value();
    throw new IllegalArgumentException();
  }

  @Test
  public void testEliasGammaWrite() {
    checkWrite(new EliasGammaInteger(0), "1");
    checkWrite(new EliasGammaInteger(1), "010");
    checkWrite(new EliasGammaInteger(2), "011");
    checkWrite(new EliasGammaInteger(3), "00100");
    checkWrite(new EliasGammaInteger(4), "00101");
    checkWrite(new EliasGammaInteger(5), "00110");
    checkWrite(new EliasGammaInteger(6), "00111");
    checkWrite(new EliasGammaInteger(7), "0001000");
    checkWrite(new EliasGammaInteger(8), "0001001");
    checkWrite(new EliasGammaInteger(15), "000010000");
  }

  @Test
  public void testEliasDeltaWrite() {
    checkWrite(new EliasDeltaInteger(0), "1");
    checkWrite(new EliasDeltaInteger(1), "0100");
    checkWrite(new EliasDeltaInteger(2), "0101");
    checkWrite(new EliasDeltaInteger(3), "01100");
    checkWrite(new EliasDeltaInteger(4), "01101");
    checkWrite(new EliasDeltaInteger(5), "01110");
    checkWrite(new EliasDeltaInteger(6), "01111");
    checkWrite(new EliasDeltaInteger(7), "00100000");
    checkWrite(new EliasDeltaInteger(8), "00100001");
  }

  @Test
  public void testEliasOmegaWrite() {
    checkWrite(new EliasOmegaInteger(0), "0");
    checkWrite(new EliasOmegaInteger(1), "100");
    checkWrite(new EliasOmegaInteger(2), "110");
    checkWrite(new EliasOmegaInteger(3), "101000");
    checkWrite(new EliasOmegaInteger(4), "101010");
    checkWrite(new EliasOmegaInteger(5), "101100");
    checkWrite(new EliasOmegaInteger(6), "101110");
    checkWrite(new EliasOmegaInteger(7), "1110000");
    checkWrite(new EliasOmegaInteger(8), "1110010");
  }

  @Test
  public void testRead() {
    assertEquals(0, new EliasGammaInteger().readFrom(new MockBitInputStream("1")).value());
    assertEquals(1, new EliasGammaInteger().readFrom(new MockBitInputStream("010")).value());
    assertEquals(3, new EliasGammaInteger().readFrom(new MockBitInputStream("00100")).value());
    assertEquals(7, new EliasGammaInteger().readFrom(new MockBitInputStream("0001000")).value());

    assertEquals(0, new EliasDeltaInteger().readFrom(new MockBitInputStream("1")).value());
    assertEquals(1, new EliasDeltaInteger().readFrom(new MockBitInputStream("0100")).value());
    assertEquals(3, new EliasDeltaInteger().readFrom(new MockBitInputStream("01100")).value());
    assertEquals(7, new EliasDeltaInteger().readFrom(new MockBitInputStream("00100000")).value());

    assertEquals(0, new EliasOmegaInteger().readFrom(new MockBitInputStream("0")).value());
    assertEquals(1, new EliasOmegaInteger().readFrom(new MockBitInputStream("100")).value());
    assertEquals(3, new EliasOmegaInteger().readFrom(new MockBitInputStream("101000")).value());
    assertEquals(7, new EliasOmegaInteger().readFrom(new MockBitInputStream("1110000")).value());
  }

  @Test
  public void testRoundTripRange() {
    for (long value = 0; value <= 5000; value++) {
      checkRoundTrip(new EliasGammaInteger(value), new EliasGammaInteger(), value);
      checkRoundTrip(new EliasDeltaInteger(value), new EliasDeltaInteger(), value);
      checkRoundTrip(new EliasOmegaInteger(value), new EliasOmegaInteger(), value);
    }
  }

  @Test
  public void testRoundTripMaximumValue() {
    checkRoundTrip(new EliasGammaInteger(Long.MAX_VALUE), new EliasGammaInteger(), Long.MAX_VALUE);
    checkRoundTrip(new EliasDeltaInteger(Long.MAX_VALUE), new EliasDeltaInteger(), Long.MAX_VALUE);
    checkRoundTrip(new EliasOmegaInteger(Long.MAX_VALUE), new EliasOmegaInteger(), Long.MAX_VALUE);
  }

  @Test
  public void testInvalidValues() {
    try {
      new EliasGammaInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new EliasDeltaInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new EliasOmegaInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

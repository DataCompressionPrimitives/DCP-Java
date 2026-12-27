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

import org.dcp.entities.primitives.EvenRodehInteger;
import org.dcp.entities.primitives.LevensteinInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class EvenRodehLevensteinIntegerTest {

  private static String writeEvenRodeh(final long value) {
    final BitOutputStream output = new MockBitOutputStream();
    final EvenRodehInteger encoded = new EvenRodehInteger(value);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  private static String writeLevenstein(final long value) {
    final BitOutputStream output = new MockBitOutputStream();
    final LevensteinInteger encoded = new LevensteinInteger(value);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  @Test
  public void testEvenRodehWrite() {
    assertEquals("000", writeEvenRodeh(0));
    assertEquals("001", writeEvenRodeh(1));
    assertEquals("010", writeEvenRodeh(2));
    assertEquals("011", writeEvenRodeh(3));
    assertEquals("1000", writeEvenRodeh(4));
    assertEquals("1010", writeEvenRodeh(5));
    assertEquals("1100", writeEvenRodeh(6));
    assertEquals("1110", writeEvenRodeh(7));
    assertEquals("10010000", writeEvenRodeh(8));
    assertEquals("10010010", writeEvenRodeh(9));
    assertEquals("101100000", writeEvenRodeh(16));
  }

  @Test
  public void testEvenRodehRead() {
    assertEquals(0, new EvenRodehInteger().readFrom(new MockBitInputStream("000")).value());
    assertEquals(3, new EvenRodehInteger().readFrom(new MockBitInputStream("011")).value());
    assertEquals(4, new EvenRodehInteger().readFrom(new MockBitInputStream("1000")).value());
    assertEquals(8, new EvenRodehInteger().readFrom(new MockBitInputStream("10010000")).value());
    assertEquals(16, new EvenRodehInteger().readFrom(new MockBitInputStream("101100000")).value());
  }

  @Test
  public void testLevensteinWrite() {
    assertEquals("0", writeLevenstein(0));
    assertEquals("10", writeLevenstein(1));
    assertEquals("1100", writeLevenstein(2));
    assertEquals("1101", writeLevenstein(3));
    assertEquals("1110000", writeLevenstein(4));
    assertEquals("1110001", writeLevenstein(5));
    assertEquals("1110010", writeLevenstein(6));
    assertEquals("1110011", writeLevenstein(7));
  }

  @Test
  public void testLevensteinRead() {
    assertEquals(0, new LevensteinInteger().readFrom(new MockBitInputStream("0")).value());
    assertEquals(1, new LevensteinInteger().readFrom(new MockBitInputStream("10")).value());
    assertEquals(2, new LevensteinInteger().readFrom(new MockBitInputStream("1100")).value());
    assertEquals(4, new LevensteinInteger().readFrom(new MockBitInputStream("1110000")).value());
    assertEquals(5, new LevensteinInteger().readFrom(new MockBitInputStream("1110001")).value());
  }

  @Test
  public void testEvenRodehRoundTrip() {
    for (long value = 0; value <= 20000; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      final EvenRodehInteger original = new EvenRodehInteger(value);
      original.writeTo(output);
      final BitInputStream input = new MockBitInputStream(output.toString());
      final EvenRodehInteger decoded = new EvenRodehInteger().readFrom(input);
      assertEquals(value, decoded.value());
    }
  }

  @Test
  public void testLevensteinRoundTrip() {
    for (long value = 0; value <= 20000; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      final LevensteinInteger original = new LevensteinInteger(value);
      original.writeTo(output);
      final BitInputStream input = new MockBitInputStream(output.toString());
      final LevensteinInteger decoded = new LevensteinInteger().readFrom(input);
      assertEquals(value, decoded.value());
    }
  }

  @Test
  public void testMaximumValueRoundTrip() {
    final BitOutputStream evenOutput = new MockBitOutputStream();
    final EvenRodehInteger evenMax = new EvenRodehInteger(Long.MAX_VALUE);
    evenMax.writeTo(evenOutput);
    assertEquals(
        Long.MAX_VALUE,
        new EvenRodehInteger().readFrom(new MockBitInputStream(evenOutput.toString())).value());

    final BitOutputStream levOutput = new MockBitOutputStream();
    final LevensteinInteger levMax = new LevensteinInteger(Long.MAX_VALUE);
    levMax.writeTo(levOutput);
    assertEquals(
        Long.MAX_VALUE,
        new LevensteinInteger().readFrom(new MockBitInputStream(levOutput.toString())).value());
  }

  @Test
  public void testInvalid() {
    try {
      new EvenRodehInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new LevensteinInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

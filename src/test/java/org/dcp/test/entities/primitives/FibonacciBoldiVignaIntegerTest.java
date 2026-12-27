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

import org.dcp.entities.primitives.BoldiVignaInteger;
import org.dcp.entities.primitives.EliasGammaInteger;
import org.dcp.entities.primitives.FibonacciInteger;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class FibonacciBoldiVignaIntegerTest {

  private static String writeFib(final long value) {
    final BitOutputStream output = new MockBitOutputStream();
    final FibonacciInteger encoded = new FibonacciInteger(value);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  private static String writeZeta(final long value, final int k) {
    final BitOutputStream output = new MockBitOutputStream();
    final BoldiVignaInteger encoded = new BoldiVignaInteger(value, k);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  @Test
  public void testFibonacciWrite() {
    assertEquals("11", writeFib(0));
    assertEquals("011", writeFib(1));
    assertEquals("0011", writeFib(2));
    assertEquals("1011", writeFib(3));
    assertEquals("00011", writeFib(4));
    assertEquals("10011", writeFib(5));
    assertEquals("01011", writeFib(6));
    assertEquals("000011", writeFib(7));
    assertEquals("100011", writeFib(8));
  }

  @Test
  public void testFibonacciRead() {
    assertEquals(0, new FibonacciInteger().readFrom(new MockBitInputStream("11")).value());
    assertEquals(1, new FibonacciInteger().readFrom(new MockBitInputStream("011")).value());
    assertEquals(3, new FibonacciInteger().readFrom(new MockBitInputStream("1011")).value());
    assertEquals(7, new FibonacciInteger().readFrom(new MockBitInputStream("000011")).value());
    assertEquals(8, new FibonacciInteger().readFrom(new MockBitInputStream("100011")).value());
  }

  @Test
  public void testFibonacciRoundTrip() {
    for (long value = 0; value <= 30000; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      new FibonacciInteger(value).writeTo(output);
      final FibonacciInteger decoded =
          new FibonacciInteger().readFrom(new MockBitInputStream(output.toString()));
      assertEquals(value, decoded.value());
    }
    final BitOutputStream maxOutput = new MockBitOutputStream();
    new FibonacciInteger(Long.MAX_VALUE).writeTo(maxOutput);
    assertEquals(
        Long.MAX_VALUE,
        new FibonacciInteger().readFrom(new MockBitInputStream(maxOutput.toString())).value());
  }

  @Test
  public void testBoldiVignaK1EqualsGamma() {
    for (long value = 0; value <= 5000; value++) {
      assertEquals(write(new EliasGammaInteger(value)), writeZeta(value, 1));
    }
  }

  private static String write(final org.dcp.entities.bit.BitStreamSerializable<?> value) {
    final BitOutputStream output = new MockBitOutputStream();
    value.writeTo(output);
    return output.toString();
  }

  @Test
  public void testBoldiVignaWrite() {
    assertEquals("10", writeZeta(0, 2));
    assertEquals("110", writeZeta(1, 2));
    assertEquals("111", writeZeta(2, 2));
    assertEquals("01000", writeZeta(3, 2));
    assertEquals("01001", writeZeta(4, 2));
    assertEquals("01010", writeZeta(5, 2));
    assertEquals("01011", writeZeta(6, 2));
    assertEquals("011000", writeZeta(7, 2));
    assertEquals("011001", writeZeta(8, 2));

    assertEquals("100", writeZeta(0, 3));
    assertEquals("1010", writeZeta(1, 3));
    assertEquals("1011", writeZeta(2, 3));
    assertEquals("1100", writeZeta(3, 3));
  }

  @Test
  public void testBoldiVignaRead() {
    assertEquals(0, new BoldiVignaInteger(0, 2).readFrom(new MockBitInputStream("10")).value());
    assertEquals(1, new BoldiVignaInteger(0, 2).readFrom(new MockBitInputStream("110")).value());
    assertEquals(3, new BoldiVignaInteger(0, 2).readFrom(new MockBitInputStream("01000")).value());
    assertEquals(8, new BoldiVignaInteger(0, 2).readFrom(new MockBitInputStream("011001")).value());
    assertEquals(3, new BoldiVignaInteger(0, 3).readFrom(new MockBitInputStream("1100")).value());
  }

  @Test
  public void testBoldiVignaRoundTrip() {
    for (int k = 1; k <= 15; k++) {
      for (long value = 0; value <= 2000; value++) {
        final BitOutputStream output = new MockBitOutputStream();
        new BoldiVignaInteger(value, k).writeTo(output);
        final BoldiVignaInteger decoded =
            new BoldiVignaInteger(0, k).readFrom(new MockBitInputStream(output.toString()));
        assertEquals("k=" + k + " value=" + value, value, decoded.value());
      }
    }
  }

  @Test
  public void testBoldiVignaMaximumValue() {
    for (int k = 1; k <= 15; k++) {
      final BitOutputStream output = new MockBitOutputStream();
      new BoldiVignaInteger(Long.MAX_VALUE, k).writeTo(output);
      final BoldiVignaInteger decoded =
          new BoldiVignaInteger(0, k).readFrom(new MockBitInputStream(output.toString()));
      assertEquals("k=" + k, Long.MAX_VALUE, decoded.value());
    }
  }

  @Test
  public void testInvalid() {
    try {
      new FibonacciInteger(-1);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BoldiVignaInteger(-1, 2);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BoldiVignaInteger(0, 0);
      fail("Should reject k < 1");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BoldiVignaInteger(0, 16);
      fail("Should reject k > 15");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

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

import org.dcp.entities.primitives.TabooInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.dcp.util.EntropyUtil;
import org.junit.Test;

public class TabooIntegerTest {

  @Test
  public void testBasicFunctionality() {
    // Default taboo pattern "10" (value 2)
    TabooInteger tInt = new TabooInteger(5);
    assertEquals(5, tInt.value());
    assertEquals(2, tInt.getTabooPattern().value());

    // Custom base/pattern value
    TabooInteger tIntBase = new TabooInteger(7, 10);
    assertEquals(7, tIntBase.value());
    assertEquals(10, tIntBase.getTabooPattern().value());

    // UnsignedInteger constructor
    UnsignedInteger tabooPattern = new UnsignedInteger(15, 4);
    TabooInteger tIntPattern = new TabooInteger(8, tabooPattern);
    assertEquals(8, tIntPattern.value());
    assertEquals(tabooPattern, tIntPattern.getTabooPattern());

    try {
      new TabooInteger(-1, 10);
      fail("Should throw IllegalArgumentException for negative value");
    } catch (IllegalArgumentException ie) {
      // Good
    }
    try {
      new TabooInteger(1, (UnsignedInteger) null);
      fail("Should throw IllegalArgumentException for null tabooPattern");
    } catch (IllegalArgumentException ie) {
      // Good
    }
  }

  @Test
  public void testGetSizeInBits() {
    // Default pattern "10" has n=2 bits and digit base 2^2-1 = 3.
    // 0 is only the taboo pattern.
    assertEquals(2, new TabooInteger(0).getSizeInBits());
    // 1..3 fit in one base-3 digit plus the taboo pattern.
    assertEquals(4, new TabooInteger(1).getSizeInBits());
    assertEquals(4, new TabooInteger(3).getSizeInBits());
    // 4 needs two base-3 digits plus the taboo pattern.
    assertEquals(6, new TabooInteger(4).getSizeInBits());

    // General formula check.
    TabooInteger t12 = new TabooInteger(12, 5);
    int n = EntropyUtil.findSizeOfBitsToHold(5);
    long base = EntropyUtil.findMaximumValueRepresentible(n);
    int digits = EntropyUtil.findSizeOfDigitsToHold(12, base);
    assertEquals((digits + 1) * n, t12.getSizeInBits());
  }

  @Test
  public void testReadFunctionality() {
    // Default pattern "10" (value 2, base 3):
    // 0 -> "10", 1 -> "0010", 2 -> "0110", 3 -> "1110", 4 -> "000010"
    TabooInteger t = new TabooInteger(0);
    assertEquals(0, t.readFrom(new MockBitInputStream("10")).value());
    assertEquals(1, t.readFrom(new MockBitInputStream("0010")).value());
    assertEquals(2, t.readFrom(new MockBitInputStream("0110")).value());
    assertEquals(3, t.readFrom(new MockBitInputStream("1110")).value());
    assertEquals(4, t.readFrom(new MockBitInputStream("000010")).value());

    // Pattern "11" (value 3, base 3).
    TabooInteger tBase3 = new TabooInteger(0, 3);
    assertEquals(0, tBase3.readFrom(new MockBitInputStream("11")).value());
    assertEquals(1, tBase3.readFrom(new MockBitInputStream("0011")).value());
    assertEquals(2, tBase3.readFrom(new MockBitInputStream("0111")).value());
    assertEquals(3, tBase3.readFrom(new MockBitInputStream("1011")).value());
    assertEquals(4, tBase3.readFrom(new MockBitInputStream("000011")).value());

    // Pattern "00" (value 0, base 3, digits shifted past 0).
    TabooInteger tBase0 = new TabooInteger(0, new UnsignedInteger(0, 2));
    assertEquals(0, tBase0.readFrom(new MockBitInputStream("00")).value());
    assertEquals(1, tBase0.readFrom(new MockBitInputStream("0100")).value());
    assertEquals(2, tBase0.readFrom(new MockBitInputStream("1000")).value());
    assertEquals(3, tBase0.readFrom(new MockBitInputStream("1100")).value());
  }

  @Test
  public void testWriteFunctionality() {
    // Pattern "10" (value 2, base 3).
    BitOutputStream out = new MockBitOutputStream();
    new TabooInteger(0).writeTo(out);
    assertEquals("10", out.toString());
    new TabooInteger(1).writeTo(out);
    assertEquals("100010", out.toString());
    new TabooInteger(2).writeTo(out);
    assertEquals("1000100110", out.toString());
    new TabooInteger(3).writeTo(out);
    assertEquals("10001001101110", out.toString());
    new TabooInteger(4).writeTo(out);
    assertEquals("10001001101110000010", out.toString());

    // Pattern "11" (value 3, base 3).
    BitOutputStream out3 = new MockBitOutputStream();
    new TabooInteger(0, 3).writeTo(out3);
    assertEquals("11", out3.toString());
    new TabooInteger(1, 3).writeTo(out3);
    assertEquals("110011", out3.toString());
    new TabooInteger(2, 3).writeTo(out3);
    assertEquals("1100110111", out3.toString());

    // Pattern "00" (value 0, base 3).
    BitOutputStream out0 = new MockBitOutputStream();
    new TabooInteger(0, new UnsignedInteger(0, 2)).writeTo(out0);
    assertEquals("00", out0.toString());
    new TabooInteger(1, new UnsignedInteger(0, 2)).writeTo(out0);
    assertEquals("000100", out0.toString());

    // 1-bit taboo patterns reduce to unary codes.
    BitOutputStream unary1 = new MockBitOutputStream();
    new TabooInteger(3, new UnsignedInteger(1, 1)).writeTo(unary1);
    assertEquals("0001", unary1.toString());

    BitOutputStream unary0 = new MockBitOutputStream();
    new TabooInteger(3, new UnsignedInteger(0, 1)).writeTo(unary0);
    assertEquals("1110", unary0.toString());
  }

  @Test
  public void testRoundTrip() {
    for (long value = 0; value <= 200; value++) {
      for (long pattern : new long[] {2, 3, 4, 5, 10}) {
        final TabooInteger original = new TabooInteger(value, pattern);
        final BitOutputStream out = new MockBitOutputStream();
        original.writeTo(out);
        assertEquals(original.getSizeInBits(), out.toString().length());
        final TabooInteger decoded =
            new TabooInteger(0, pattern).readFrom(new MockBitInputStream(out.toString()));
        assertEquals(value, decoded.value());
      }
    }
    for (long value = 0; value <= 20; value++) {
      final TabooInteger unary = new TabooInteger(value, new UnsignedInteger(1, 1));
      final BitOutputStream out = new MockBitOutputStream();
      unary.writeTo(out);
      assertEquals(unary.getSizeInBits(), out.toString().length());
      assertEquals(
          value,
          new TabooInteger(0, new UnsignedInteger(1, 1))
              .readFrom(new MockBitInputStream(out.toString()))
              .value());
    }
  }

  @Test
  public void testEqualsAndToString() {
    TabooInteger t = new TabooInteger(5, 10);
    assertEquals(t, new TabooInteger(5, 10));
    assertEquals(t, Long.valueOf(5));
    assertEquals(t, Integer.valueOf(5));
    assertEquals(t, (Number) 5L);
    assertEquals("5", t.toString());
  }
}

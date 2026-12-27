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

import org.dcp.entities.primitives.BigInteger;
import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.StartStopInteger;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class LargeIntegerAndStartStopTest {

  private static java.math.BigInteger big(final String value) {
    return new java.math.BigInteger(value);
  }

  @Test
  public void testBigUnsignedInteger() {
    final BitOutputStream output = new MockBitOutputStream();
    final BigUnsignedInteger encoded = new BigUnsignedInteger(big("255"), 8);
    encoded.writeTo(output);
    assertEquals("11111111", output.toString());
    assertEquals(
        big("255"),
        new BigUnsignedInteger(8).readFrom(new MockBitInputStream(output.toString())).value());

    final java.math.BigInteger large =
        big("123456789012345678901234567890123456789012345678901234567890");
    final BitOutputStream largeOutput = new MockBitOutputStream();
    new BigUnsignedInteger(large, 200).writeTo(largeOutput);
    assertEquals(200, largeOutput.toString().length());
    assertEquals(
        large,
        new BigUnsignedInteger(200)
            .readFrom(new MockBitInputStream(largeOutput.toString()))
            .value());

    assertEquals(big("0"), new BigUnsignedInteger(0).value());
    assertEquals("0", new BigUnsignedInteger(big("0"), 4).toString());
  }

  @Test
  public void testBigUnsignedIntegerInvalid() {
    try {
      new BigUnsignedInteger(big("-1"), 8);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigUnsignedInteger(big("256"), 8);
      fail("Should reject value that does not fit");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigUnsignedInteger(big("0"), -1);
      fail("Should reject negative size");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testBigInteger() {
    final BitOutputStream positiveOutput = new MockBitOutputStream();
    new BigInteger(big("5"), 8).writeTo(positiveOutput);
    assertEquals("00000101", positiveOutput.toString());
    assertEquals(
        big("5"),
        new BigInteger(8).readFrom(new MockBitInputStream(positiveOutput.toString())).value());

    final BitOutputStream negativeOutput = new MockBitOutputStream();
    new BigInteger(big("-5"), 8).writeTo(negativeOutput);
    assertEquals("10000101", negativeOutput.toString());
    assertEquals(
        big("-5"),
        new BigInteger(8).readFrom(new MockBitInputStream(negativeOutput.toString())).value());

    final java.math.BigInteger[] values = {
      big("0"),
      big("1"),
      big("-1"),
      big("127"),
      big("-127"),
      big("123456789012345678901234567890123456789012345678901234567890"),
      big("-123456789012345678901234567890123456789012345678901234567890")
    };
    for (final java.math.BigInteger value : values) {
      final int size = value.abs().bitLength() + 1;
      final BitOutputStream output = new MockBitOutputStream();
      new BigInteger(value, size).writeTo(output);
      assertEquals(size, output.toString().length());
      assertEquals(
          value, new BigInteger(size).readFrom(new MockBitInputStream(output.toString())).value());
    }
  }

  @Test
  public void testBigIntegerInvalid() {
    try {
      new BigInteger(big("128"), 8);
      fail("Should reject value that does not fit magnitude");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigInteger(0);
      fail("Should reject size 0");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  private static String writeStartStop(final long value, final int... steps) {
    final BitOutputStream output = new MockBitOutputStream();
    final StartStopInteger encoded = new StartStopInteger(value, steps);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  @Test
  public void testStartStopWrite() {
    assertEquals("100", writeStartStop(0, 2, 3));
    assertEquals("111", writeStartStop(3, 2, 3));
    assertEquals("000000", writeStartStop(4, 2, 3));
    assertEquals("011111", writeStartStop(35, 2, 3));

    assertEquals("010001", writeStartStop(5, 2, 2, 2));
    assertEquals("00000000", writeStartStop(20, 2, 2, 2));
    assertEquals("10", writeStartStop(2, 2));
  }

  @Test
  public void testStartStopRead() {
    assertEquals(
        0, new StartStopInteger(new int[] {2, 3}).readFrom(new MockBitInputStream("100")).value());
    assertEquals(
        4,
        new StartStopInteger(new int[] {2, 3}).readFrom(new MockBitInputStream("000000")).value());
    assertEquals(
        5,
        new StartStopInteger(new int[] {2, 2, 2})
            .readFrom(new MockBitInputStream("010001"))
            .value());
    assertEquals(
        20,
        new StartStopInteger(new int[] {2, 2, 2})
            .readFrom(new MockBitInputStream("00000000"))
            .value());
  }

  @Test
  public void testStartStopRoundTrip() {
    for (long value = 0; value <= 83; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      new StartStopInteger(value, 2, 2, 2).writeTo(output);
      assertEquals(
          value,
          new StartStopInteger(new int[] {2, 2, 2})
              .readFrom(new MockBitInputStream(output.toString()))
              .value());
      assertEquals(
          new StartStopInteger(value, 2, 2, 2).getSizeInBits(), output.toString().length());
    }
    for (long value = 0; value <= 1031; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      new StartStopInteger(value, 3, 7).writeTo(output);
      assertEquals(
          value,
          new StartStopInteger(new int[] {3, 7})
              .readFrom(new MockBitInputStream(output.toString()))
              .value());
    }
    final BitOutputStream singleOutput = new MockBitOutputStream();
    new StartStopInteger(7, 3).writeTo(singleOutput);
    assertEquals(
        7,
        new StartStopInteger(new int[] {3})
            .readFrom(new MockBitInputStream(singleOutput.toString()))
            .value());
    final BitOutputStream wideOutput = new MockBitOutputStream();
    new StartStopInteger(Long.MAX_VALUE, 63).writeTo(wideOutput);
    assertEquals(
        Long.MAX_VALUE,
        new StartStopInteger(new int[] {63})
            .readFrom(new MockBitInputStream(wideOutput.toString()))
            .value());
  }

  @Test
  public void testStartStopInvalid() {
    try {
      new StartStopInteger(36, 2, 3);
      fail("Should reject value outside stages");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new StartStopInteger(-1, 2, 3);
      fail("Should reject negative value");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new StartStopInteger(0);
      fail("Should reject empty step array");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

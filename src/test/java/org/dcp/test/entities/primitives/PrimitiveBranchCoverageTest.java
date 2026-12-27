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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.dcp.entities.bit.Bit;
import org.dcp.entities.primitives.AdaptiveRiceInteger;
import org.dcp.entities.primitives.BigDecimal;
import org.dcp.entities.primitives.BigInteger;
import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.Boolean;
import org.dcp.entities.primitives.ExponentialGolombInteger;
import org.dcp.entities.primitives.GammaGolombInteger;
import org.dcp.entities.primitives.GolombInteger;
import org.dcp.entities.primitives.Integer;
import org.dcp.entities.primitives.RiceInteger;
import org.dcp.io.impl.MockBitInputStream;
import org.junit.Test;

public class PrimitiveBranchCoverageTest {

  private static java.math.BigInteger big(final String value) {
    return new java.math.BigInteger(value);
  }

  private static String zeros(final int count) {
    final StringBuilder builder = new StringBuilder(count);
    for (int index = 0; index < count; index++) builder.append('0');
    return builder.toString();
  }

  @Test
  public void testBooleanEqualsBranches() {
    final Boolean trueValue = new Boolean(true);
    final Boolean falseValue = new Boolean(false);
    assertTrue(trueValue.equals(trueValue));
    assertTrue(trueValue.equals(new Boolean(true)));
    assertTrue(trueValue.equals(Bit.TRUE));
    assertTrue(trueValue.equals(java.lang.Boolean.TRUE));
    assertTrue(trueValue.equals("1"));
    assertTrue(trueValue.equals('1'));
    assertTrue(trueValue.equals(Long.valueOf(1)));
    assertFalse(trueValue.equals("2"));
    assertFalse(trueValue.equals('2'));
    assertFalse(trueValue.equals(Long.valueOf(2)));
    assertFalse(trueValue.equals(new Object()));
    assertFalse(trueValue.equals(null));
    assertFalse(falseValue.equals(trueValue));
    assertEquals("true", trueValue.toString());
    assertEquals("false", falseValue.toString());
    assertTrue(new Boolean(Bit.TRUE).value());
  }

  @Test
  public void testIntegerBranches() {
    final Integer value = new Integer(17, 8);
    assertEquals(8, value.getSizeInBits());
    assertTrue(value.equals(value));
    assertTrue(value.equals(new Integer(17, 8)));
    assertTrue(value.equals(java.lang.Integer.valueOf(17)));
    assertTrue(value.equals(java.lang.Long.valueOf(17L)));
    assertTrue(value.equals((Number) java.lang.Double.valueOf(17.0)));
    assertFalse(value.equals((Object) null));
    assertFalse(value.equals("17"));
    assertEquals("17", value.toString());
    assertEquals(17L, value.value());
  }

  @Test
  public void testGolombFamilyBranches() {
    final GolombInteger golomb = new GolombInteger(5, 3);
    assertEquals(3L, golomb.getParameter());
    assertTrue(golomb.equals(golomb));
    assertTrue(golomb.equals(new GolombInteger(5, 3)));
    assertTrue(golomb.equals(java.lang.Integer.valueOf(5)));
    assertFalse(golomb.equals((Object) null));
    assertFalse(golomb.equals("5"));
    assertEquals("5", golomb.toString());
    try {
      new GolombInteger(-1, 3);
      fail("negative value rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }

    final GammaGolombInteger gamma = new GammaGolombInteger(5, 3);
    assertEquals(3L, gamma.getParameter());
    assertTrue(gamma.equals(gamma));
    assertTrue(gamma.equals(new GammaGolombInteger(5, 3)));
    assertTrue(gamma.equals(java.lang.Integer.valueOf(5)));
    assertFalse(gamma.equals((Object) null));
    assertFalse(gamma.equals("5"));
    assertEquals("5", gamma.toString());
    try {
      new GammaGolombInteger(-1, 3);
      fail("negative value rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }

    final RiceInteger rice = new RiceInteger(5, 3);
    assertEquals(3, rice.getParameter());
    assertTrue(rice.equals(rice));
    assertTrue(rice.equals(new RiceInteger(5, 3)));
    assertTrue(rice.equals(java.lang.Integer.valueOf(5)));
    assertFalse(rice.equals((Object) null));
    assertFalse(rice.equals("5"));
    assertEquals("5", rice.toString());
    try {
      new RiceInteger(-1, 3);
      fail("negative value rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new RiceInteger(5, 64);
      fail("parameter above 63 rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new RiceInteger(0, 63).readFrom(new MockBitInputStream("10" + zeros(63)));
      fail("quotient with k=63 rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }

    final ExponentialGolombInteger exponential = new ExponentialGolombInteger(5, 3);
    assertEquals(3, exponential.getParameter());
    assertTrue(exponential.equals(exponential));
    assertTrue(exponential.equals(new ExponentialGolombInteger(5, 3)));
    assertTrue(exponential.equals(java.lang.Integer.valueOf(5)));
    assertFalse(exponential.equals((Object) null));
    assertFalse(exponential.equals("5"));
    assertEquals("5", exponential.toString());
    try {
      new ExponentialGolombInteger(-1, 3);
      fail("negative value rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new ExponentialGolombInteger(5, 64);
      fail("parameter above 63 rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testExponentialGolombOutOfRange() {
    // Gamma(1) = 010, followed by 63 remainder bits for parameter 63.
    final String bits = "010" + zeros(63);
    try {
      new ExponentialGolombInteger(0, 63).readFrom(new MockBitInputStream(bits));
      fail("quotient with k=63 must be rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testAdaptiveRiceBranches() {
    final AdaptiveRiceInteger adaptive = new AdaptiveRiceInteger(5, 3);
    assertEquals(3, adaptive.getParameter());
    assertEquals(2, adaptive.getNextParameter());
    assertTrue(adaptive.equals(adaptive));
    assertTrue(adaptive.equals(new AdaptiveRiceInteger(5, 3)));
    assertTrue(adaptive.equals(java.lang.Integer.valueOf(5)));
    assertFalse(adaptive.equals((Object) null));
    assertFalse(adaptive.equals("5"));
    assertEquals("5", adaptive.toString());
    try {
      new AdaptiveRiceInteger(-1, 3);
      fail("negative value rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new AdaptiveRiceInteger(5, 64);
      fail("parameter above 63 rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testBigIntegerEqualsAndInvalid() {
    final BigUnsignedInteger unsigned = new BigUnsignedInteger(big("17"), 8);
    assertTrue(unsigned.equals(unsigned));
    assertTrue(unsigned.equals(new BigUnsignedInteger(big("17"), 8)));
    assertTrue(unsigned.equals(big("17")));
    assertTrue(unsigned.equals(java.lang.Integer.valueOf(17)));
    assertFalse(unsigned.equals((Object) null));
    assertFalse(unsigned.equals("17"));
    assertEquals("17", unsigned.toString());
    try {
      new BigUnsignedInteger(null, 8);
      fail("null rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }

    final BigInteger signed = new BigInteger(big("17"), 8);
    assertEquals(8, signed.getSizeInBits());
    assertTrue(signed.equals(signed));
    assertTrue(signed.equals(new BigInteger(big("17"), 8)));
    assertTrue(signed.equals(big("17")));
    assertTrue(signed.equals(java.lang.Integer.valueOf(17)));
    assertFalse(signed.equals((Object) null));
    assertFalse(signed.equals("17"));
    assertEquals("17", signed.toString());
    try {
      new BigInteger(null, 8);
      fail("null rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }

    final BigDecimal decimal = new BigDecimal(new java.math.BigDecimal("-12.50"), 24, 8);
    assertTrue(decimal.equals(decimal));
    assertTrue(decimal.equals(new BigDecimal(new java.math.BigDecimal("-12.50"), 24, 8)));
    assertTrue(decimal.equals(new java.math.BigDecimal("-12.50")));
    assertFalse(decimal.equals((Object) null));
    assertFalse(decimal.equals("12.5"));
    assertEquals("-12.50", decimal.toString());
    try {
      new BigDecimal(null, 8, 8);
      fail("null rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigDecimal(java.math.BigDecimal.ONE, 0, 8);
      fail("invalid value size rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigDecimal(java.math.BigDecimal.ONE, 8, 0);
      fail("invalid scale size rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

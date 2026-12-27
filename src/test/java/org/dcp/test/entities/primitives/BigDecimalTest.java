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

import org.dcp.entities.primitives.BigDecimal;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class BigDecimalTest {

  private static java.math.BigDecimal decimal(final String value) {
    return new java.math.BigDecimal(value);
  }

  @Test
  public void testRoundTrip() {
    final String[] values = {
      "0",
      "1",
      "-1",
      "123.456",
      "-123.456",
      "0.000001",
      "100",
      "1E+2",
      "999999999999999999999999999999.000000000001"
    };
    for (final String text : values) {
      final java.math.BigDecimal value = decimal(text);
      final int valueBits = value.unscaledValue().abs().bitLength() + 1;
      final int scaleBits = java.math.BigInteger.valueOf(value.scale()).abs().bitLength() + 1;
      final BitOutputStream output = new MockBitOutputStream();
      final BigDecimal encoded = new BigDecimal(value, valueBits, scaleBits);
      encoded.writeTo(output);
      assertEquals(encoded.getSizeInBits(), output.toString().length());
      final BigDecimal decoded =
          new BigDecimal(valueBits, scaleBits).readFrom(new MockBitInputStream(output.toString()));
      assertEquals(value, decoded.value());
    }
  }

  @Test
  public void testInvalid() {
    try {
      new BigDecimal(decimal("128"), 8, 8);
      fail("Should reject value that does not fit");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigDecimal(decimal("1.23"), 8, 1);
      fail("Should reject scale that does not fit");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new BigDecimal(0, 8);
      fail("Should reject value size below 1");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

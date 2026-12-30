/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.radio;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.radio.AprsBase91;
import org.junit.Test;

public class AprsBase91Test {

  @Test
  public void testAprsBase91() {
    assertEquals("!!!!", AprsBase91.encode(0, 4));
    assertEquals(0, AprsBase91.decode("!!!!"));
    for (final long value : new long[] {1, 90, 91, 123456, 753570}) {
      final String encoded = AprsBase91.encode(value, 4);
      assertEquals(4, encoded.length());
      assertEquals(value, AprsBase91.decode(encoded));
      assertTrue(encoded.charAt(0) >= 33 && encoded.charAt(0) <= 123);
    }
    assertEquals(123456789L, AprsBase91.decode(AprsBase91.encode(123456789L, 9)));
    expectIllegal(() -> AprsBase91.encode(-1, 4));
    expectIllegal(() -> AprsBase91.encode(0, 0));
    expectIllegal(() -> AprsBase91.encode(0, 11));
    expectIllegal(() -> AprsBase91.encode(91L * 91L, 2));
    expectIllegal(() -> AprsBase91.decode(null));
    expectIllegal(() -> AprsBase91.decode(""));
    assertEquals(0, AprsBase91.decode("!!!!!"));
    expectIllegal(() -> AprsBase91.decode("!!!!!!!!!!!"));
    expectIllegal(() -> AprsBase91.decode("!!!! "));
  }
}

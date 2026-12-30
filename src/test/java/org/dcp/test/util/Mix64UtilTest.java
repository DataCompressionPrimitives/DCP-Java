/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.util;

import static org.dcp.test.TestAssertions.expectIllegal;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.util.Mix64Util;
import org.junit.Test;

public class Mix64UtilTest {

  @Test
  public void testSplitMixSequenceHelpers() {
    assertEquals(0xE220A8397B1DCDAFL, Mix64Util.mix(0L));
    final double unit = Mix64Util.unitDouble(0x0123456789ABCDEFL);
    assertTrue(unit >= 0.0 && unit < 1.0);
    assertEquals(0, Mix64Util.boundedInt(123L, 1));
    final int bounded = Mix64Util.boundedInt(123L, 7);
    assertTrue(bounded >= 0 && bounded < 7);
    expectIllegal(() -> Mix64Util.boundedInt(0L, 0));
    expectIllegal(() -> Mix64Util.boundedInt(0L, -1));
  }
}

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
package org.dcp.test.entities.symbol;

import static org.junit.Assert.assertEquals;

import org.dcp.entities.symbol.Symbol;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.junit.Test;

public class SymbolCoverageTest {

  private static final class TestSymbol extends Symbol {
    TestSymbol(final int index) {
      super(index);
    }

    @Override
    public Symbol readFrom(final BitInputStream bitInputStream) {
      return new TestSymbol(indexValue);
    }

    @Override
    public void writeTo(final BitOutputStream bitOutputStream) {
      // No payload needed for this coverage test symbol.
    }
  }

  @Test
  public void testSymbolCounters() {
    final Symbol symbol = new TestSymbol(7);
    assertEquals(7, symbol.indexValue());
    assertEquals(0, symbol.numberOfOccurences());
    assertEquals(1, symbol.incrementAndGet());
    assertEquals(2, symbol.incrementAndGet());
    assertEquals(2, symbol.numberOfOccurences());
  }
}

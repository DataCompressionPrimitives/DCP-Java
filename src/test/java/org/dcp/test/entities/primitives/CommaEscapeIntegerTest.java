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

import org.dcp.entities.primitives.CommaInteger;
import org.dcp.entities.primitives.EscapeInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class CommaEscapeIntegerTest {

  private static String writeComma(final long value, final int chunkBits) {
    final BitOutputStream output = new MockBitOutputStream();
    final CommaInteger encoded = new CommaInteger(value, chunkBits);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  private static String writeEscape(final long value, final int... blockBits) {
    final BitOutputStream output = new MockBitOutputStream();
    final EscapeInteger encoded = new EscapeInteger(value, blockBits);
    encoded.writeTo(output);
    assertEquals(encoded.getSizeInBits(), output.toString().length());
    return output.toString();
  }

  @Test
  public void testCommaWrite() {
    assertEquals("11", writeComma(0, 2));
    assertEquals("0111", writeComma(1, 2));
    assertEquals("1011", writeComma(2, 2));
    assertEquals("010011", writeComma(3, 2));
    assertEquals("010111", writeComma(4, 2));
    assertEquals("101011", writeComma(8, 2));
    assertEquals("01000011", writeComma(9, 2));
    assertEquals("1001000111", writeComma(64, 2));

    assertEquals("1", writeComma(0, 1));
    assertEquals("01", writeComma(1, 1));
    assertEquals("001", writeComma(2, 1));

    assertEquals("11111111", writeComma(0, 8));
    assertEquals("0000000111111111", writeComma(1, 8));
  }

  @Test
  public void testCommaRead() {
    assertEquals(0, new CommaInteger(0, 2).readFrom(new MockBitInputStream("11")).value());
    assertEquals(1, new CommaInteger(0, 2).readFrom(new MockBitInputStream("0111")).value());
    assertEquals(8, new CommaInteger(0, 2).readFrom(new MockBitInputStream("101011")).value());
    assertEquals(64, new CommaInteger(0, 2).readFrom(new MockBitInputStream("1001000111")).value());
    assertEquals(2, new CommaInteger(0, 1).readFrom(new MockBitInputStream("001")).value());
  }

  @Test
  public void testCommaRoundTrip() {
    for (final int chunkBits : new int[] {1, 2, 3, 4, 8, 16, 32, 63}) {
      final long maximum = (chunkBits == 1 || chunkBits > 20) ? 5000 : 5000;
      for (long value = 0; value <= maximum; value++) {
        final BitOutputStream output = new MockBitOutputStream();
        new CommaInteger(value, chunkBits).writeTo(output);
        final BitInputStream input = new MockBitInputStream(output.toString());
        final CommaInteger decoded = new CommaInteger(0, chunkBits).readFrom(input);
        assertEquals(value, decoded.value());
      }
    }
  }

  @Test
  public void testCommaMaximumValue() {
    for (final int chunkBits : new int[] {2, 3, 8, 32, 63}) {
      final BitOutputStream output = new MockBitOutputStream();
      new CommaInteger(Long.MAX_VALUE, chunkBits).writeTo(output);
      final CommaInteger decoded =
          new CommaInteger(0, chunkBits).readFrom(new MockBitInputStream(output.toString()));
      assertEquals(Long.MAX_VALUE, decoded.value());
    }
  }

  @Test
  public void testEscapeWrite() {
    assertEquals("000", writeEscape(0, 3, 7));
    assertEquals("110", writeEscape(6, 3, 7));
    assertEquals("1110000000", writeEscape(7, 3, 7));
    assertEquals("1110000001", writeEscape(8, 3, 7));
    assertEquals("1111111111", writeEscape(134, 3, 7));
    assertEquals("0", writeEscape(0, 1));
    assertEquals("10", writeEscape(1, new int[] {1, 1, 1}));
    assertEquals("111", writeEscape(3, new int[] {1, 1, 1}));
  }

  @Test
  public void testEscapeRead() {
    assertEquals(0, new EscapeInteger(0, 3, 7).readFrom(new MockBitInputStream("000")).value());
    assertEquals(6, new EscapeInteger(0, 3, 7).readFrom(new MockBitInputStream("110")).value());
    assertEquals(
        7, new EscapeInteger(0, 3, 7).readFrom(new MockBitInputStream("1110000000")).value());
    assertEquals(
        134, new EscapeInteger(0, 3, 7).readFrom(new MockBitInputStream("1111111111")).value());
  }

  @Test
  public void testEscapeRoundTrip() {
    for (long value = 0; value <= 134; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      new EscapeInteger(value, 3, 7).writeTo(output);
      final EscapeInteger decoded =
          new EscapeInteger(0, 3, 7).readFrom(new MockBitInputStream(output.toString()));
      assertEquals(value, decoded.value());
    }
    for (long value = 0; value <= 5000; value++) {
      final BitOutputStream output = new MockBitOutputStream();
      new EscapeInteger(value, 8, 8, 32).writeTo(output);
      final EscapeInteger decoded =
          new EscapeInteger(0, 8, 8, 32).readFrom(new MockBitInputStream(output.toString()));
      assertEquals(value, decoded.value());
    }
  }

  @Test
  public void testEscapeTooLarge() {
    try {
      new EscapeInteger(135, 3, 7).writeTo(new MockBitOutputStream());
      fail("Should reject value outside configured blocks");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new EscapeInteger(0, 0);
      fail("Should reject non-positive block width");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new EscapeInteger(0);
      fail("Should reject empty blocks");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }
}

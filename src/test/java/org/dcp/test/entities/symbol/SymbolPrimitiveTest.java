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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import org.dcp.entities.symbol.MorseCodec;
import org.dcp.entities.symbol.SmazCodec;
import org.dcp.entities.symbol.SymbolTable;
import org.dcp.entities.symbol.Trie;
import org.dcp.entities.symbol.VariableNameCodec;
import org.dcp.entities.symbol.VaricodeCodec;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class SymbolPrimitiveTest {

  @Test
  public void testSmazCodec() {
    final byte[] text =
        "the data compression primitive string is common and shared. the data string."
            .getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = SmazCodec.encode(text);
    assertArrayEquals(text, SmazCodec.decode(encoded));
    assertTrue(encoded.length < text.length);
    assertArrayEquals(new byte[0], SmazCodec.decode(SmazCodec.encode(new byte[0])));
    final byte[] allBytes = new byte[256];
    for (int index = 0; index < 256; index++) allBytes[index] = (byte) index;
    assertArrayEquals(allBytes, SmazCodec.decode(SmazCodec.encode(allBytes)));
    try {
      SmazCodec.decode(new byte[] {(byte) 254});
      fail("Should reject truncated literal");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testVaricodeCodec() {
    final byte[][] inputs = {
      "Variable length code".getBytes(StandardCharsets.UTF_8), new byte[0], new byte[256]
    };
    for (int index = 0; index < 256; index++) inputs[2][index] = (byte) index;
    for (final byte[] input : inputs) {
      assertArrayEquals(input, VaricodeCodec.decode(VaricodeCodec.encode(input)));
    }
  }

  @Test
  public void testMorseCodec() {
    final byte[][] messages = {
      "SOS".getBytes(StandardCharsets.US_ASCII),
      "HELLO WORLD 73.".getBytes(StandardCharsets.US_ASCII),
      new byte[0]
    };
    for (final byte[] message : messages) {
      assertArrayEquals(message, MorseCodec.decode(MorseCodec.encode(message)));
    }
    try {
      MorseCodec.encode("hello".getBytes(StandardCharsets.US_ASCII));
      fail("Should reject lowercase characters");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testVariableNameCodec() {
    final byte[] input =
        "longVariableName + longVariableName * longVariableName = result; result++;"
            .getBytes(StandardCharsets.UTF_8);
    final byte[] encoded = VariableNameCodec.encode(input);
    assertArrayEquals(input, VariableNameCodec.decode(encoded));
    assertTrue(encoded.length < input.length);
    assertArrayEquals(new byte[0], VariableNameCodec.decode(VariableNameCodec.encode(new byte[0])));
    try {
      VariableNameCodec.decode(new byte[] {9});
      fail("Should reject unknown record");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testSymbolTable() {
    final SymbolTable table = new SymbolTable();
    assertEquals(0, table.add("alpha"));
    assertEquals(1, table.add("beta"));
    assertEquals(0, table.add("alpha"));
    assertEquals(2, table.size());
    assertEquals(2L, table.getOccurrences(0));
    assertEquals(1L, table.getOccurrences(1));
    assertEquals("beta", table.getSymbol(1));
    assertEquals(Integer.valueOf(0), table.getCode("alpha"));

    final BitOutputStream output = new MockBitOutputStream();
    table.writeTo(output);
    final SymbolTable decoded =
        new SymbolTable().readFrom(new MockBitInputStream(output.toString()));
    assertEquals(2, decoded.size());
    assertEquals(Integer.valueOf(0), decoded.getCode("alpha"));
    assertEquals(Integer.valueOf(1), decoded.getCode("beta"));
    assertEquals(2L, decoded.getOccurrences(0));
    assertEquals(1L, decoded.getOccurrences(1));
  }

  @Test
  public void testTrie() {
    final Trie trie = new Trie();
    trie.insert("car");
    trie.insert("cat");
    trie.insert("cart");
    trie.insert("dog");
    assertEquals(4, trie.size());
    assertTrue(trie.contains("car"));
    assertTrue(trie.contains("cart"));
    assertFalse(trie.contains("ca"));
    assertTrue(trie.startsWith("ca"));
    assertTrue(trie.startsWith("do"));
    assertFalse(trie.startsWith("dx"));
    trie.insert("car");
    assertEquals(4, trie.size());

    final BitOutputStream output = new MockBitOutputStream();
    trie.writeTo(output);
    final Trie decoded = new Trie().readFrom(new MockBitInputStream(output.toString()));
    assertEquals(4, decoded.size());
    assertTrue(decoded.contains("car"));
    assertTrue(decoded.contains("cat"));
    assertTrue(decoded.contains("cart"));
    assertTrue(decoded.contains("dog"));
    assertFalse(decoded.contains("ca"));
  }
}

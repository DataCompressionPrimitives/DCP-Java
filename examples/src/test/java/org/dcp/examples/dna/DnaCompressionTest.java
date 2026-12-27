/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.dna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Iterator;
import java.util.List;
import org.dcp.entities.symbol.SymbolIterator;
import org.dcp.entities.symbol.SymbolSequenceCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class DnaCompressionTest {

  private static Iterable<DNASymbol> strand(final String dna) {
    return () ->
        new SymbolIterator<>(
            DNASymbol.alphabet(),
            new Iterator<Character>() {
              private int position = 0;

              @Override
              public boolean hasNext() {
                return position < dna.length();
              }

              @Override
              public Character next() {
                if (!hasNext()) {
                  throw new java.util.NoSuchElementException();
                }
                return dna.charAt(position++);
              }
            });
  }

  private static String bases(final List<DNASymbol> symbols) {
    final StringBuilder builder = new StringBuilder(symbols.size());
    for (final DNASymbol symbol : symbols) {
      builder.append(symbol.base());
    }
    return builder.toString();
  }

  @Test
  public void testRealDnaStrandSymbolicCompression() {
    final SymbolSequenceCodec<DNASymbol> codec = new SymbolSequenceCodec<>(DNASymbol::fromIndex);
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    codec.writeTo(output, strand(DnaCompressionExample.TP53_FRAGMENT));
    output.flushBits();
    final byte[] encoded = output.toByteArray();

    final List<DNASymbol> decoded = codec.readFrom(new ByteArrayBitInputStream(encoded));
    assertEquals(DnaCompressionExample.TP53_FRAGMENT, bases(decoded));
    assertTrue(decoded.get(0) == DNASymbol.C);
    assertTrue(encoded.length < DnaCompressionExample.TP53_FRAGMENT.length() / 2);
    assertEquals(DnaCompressionExample.TP53_FRAGMENT, DnaCompressionExample.decode(encoded));
  }

  @Test
  public void testMultitonUniquenessAndReverseMapping() {
    assertEquals(0, DNASymbol.A.indexValue());
    assertEquals(0, DNASymbol.C.indexValue());
    assertTrue(DNASymbol.A != DNASymbol.C);
    assertFalse(DNASymbol.A.equals(DNASymbol.C));
    assertTrue(DNASymbol.fromBase('A') == DNASymbol.A);
    assertTrue(DNASymbol.alphabet().intern('A') == DNASymbol.A);
    assertEquals(4, DNASymbol.alphabet().size());
    assertEquals(Character.valueOf('A'), DNASymbol.alphabet().keyOf(DNASymbol.A));
    assertEquals(Character.valueOf('C'), DNASymbol.alphabet().keyOf(DNASymbol.C));
    assertEquals(Character.valueOf('G'), DNASymbol.alphabet().keyOf(DNASymbol.G));
    assertEquals(Character.valueOf('T'), DNASymbol.alphabet().keyOf(DNASymbol.T));
  }

  @Test
  public void testEmptyAndSingleBaseStrands() {
    final SymbolSequenceCodec<DNASymbol> codec = new SymbolSequenceCodec<>(DNASymbol::fromIndex);
    final ByteArrayBitOutputStream emptyOutput = new ByteArrayBitOutputStream();
    codec.writeTo(emptyOutput, strand(""));
    emptyOutput.flushBits();
    assertTrue(codec.readFrom(new ByteArrayBitInputStream(emptyOutput.toByteArray())).isEmpty());

    final ByteArrayBitOutputStream singleOutput = new ByteArrayBitOutputStream();
    codec.writeTo(singleOutput, strand("G"));
    singleOutput.flushBits();
    final List<DNASymbol> decoded =
        codec.readFrom(new ByteArrayBitInputStream(singleOutput.toByteArray()));
    assertEquals(1, decoded.size());
    assertTrue(decoded.get(0) == DNASymbol.G);
  }
}

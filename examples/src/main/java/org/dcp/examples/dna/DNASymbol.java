/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.dna;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.symbol.Symbol;
import org.dcp.entities.symbol.SymbolMultiton;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Unique DNA base symbols: one singleton instance per A, C, G and T.
 *
 * <p>All bases deliberately use the same {@code indexValue} (0) to demonstrate that uniqueness
 * comes from the multiton key, not the index.
 */
public final class DNASymbol extends Symbol {

  private static final SymbolMultiton<Character, DNASymbol> SYMBOLS =
      new SymbolMultiton<>(DNASymbol::create);

  public static final DNASymbol A = SYMBOLS.intern('A');
  public static final DNASymbol C = SYMBOLS.intern('C');
  public static final DNASymbol G = SYMBOLS.intern('G');
  public static final DNASymbol T = SYMBOLS.intern('T');

  private final char base;
  private final int key;

  private DNASymbol(final char base, final int key) {
    super(0);
    this.base = base;
    this.key = key;
  }

  private static DNASymbol create(final char base) {
    return new DNASymbol(base, keyForBase(base));
  }

  private static int keyForBase(final char base) {
    switch (base) {
      case 'A':
        return 0;
      case 'C':
        return 1;
      case 'G':
        return 2;
      case 'T':
        return 3;
      default:
        throw new IllegalArgumentException(String.format("Unknown DNA base: %c", base));
    }
  }

  public static SymbolMultiton<Character, DNASymbol> alphabet() {
    return SYMBOLS;
  }

  public static DNASymbol fromIndex(final int index) {
    return fromKey(index);
  }

  public static DNASymbol fromKey(final int key) {
    switch (key) {
      case 0:
        return A;
      case 1:
        return C;
      case 2:
        return G;
      case 3:
        return T;
      default:
        throw new IllegalArgumentException(String.format("Unknown DNA symbol key: %d", key));
    }
  }

  public static DNASymbol fromBase(final char base) {
    return SYMBOLS.intern(base);
  }

  public char base() {
    return base;
  }

  @Override
  public int key() {
    return key;
  }

  @Override
  public DNASymbol readFrom(final BitInputStream bitInputStream) {
    return fromKey((int) new UnsignedInteger(2).readFrom(bitInputStream).value());
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(key, 2).writeTo(bitOutputStream);
  }

  @Override
  public String toString() {
    return String.valueOf(base);
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.symbol;

import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.symbol.Symbol;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Unique DNA base symbols: one singleton instance per A, C, G and T. */
final class DNASymbol extends Symbol {

  static final DNASymbol A = new DNASymbol('A', 0);
  static final DNASymbol C = new DNASymbol('C', 1);
  static final DNASymbol G = new DNASymbol('G', 2);
  static final DNASymbol T = new DNASymbol('T', 3);

  private final char base;

  private DNASymbol(final char base, final int index) {
    super(index);
    this.base = base;
  }

  static DNASymbol fromIndex(final int index) {
    switch (index) {
      case 0:
        return A;
      case 1:
        return C;
      case 2:
        return G;
      case 3:
        return T;
      default:
        throw new IllegalArgumentException(String.format("Unknown DNA symbol index: %d", index));
    }
  }

  static DNASymbol fromBase(final char base) {
    switch (base) {
      case 'A':
        return A;
      case 'C':
        return C;
      case 'G':
        return G;
      case 'T':
        return T;
      default:
        throw new IllegalArgumentException(String.format("Unknown DNA base: %c", base));
    }
  }

  char base() {
    return base;
  }

  @Override
  public DNASymbol readFrom(final BitInputStream bitInputStream) {
    return fromIndex((int) new UnsignedInteger(2).readFrom(bitInputStream).value());
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(indexValue, 2).writeTo(bitOutputStream);
  }

  @Override
  public String toString() {
    return String.valueOf(base);
  }
}

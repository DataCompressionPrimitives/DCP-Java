/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.dna;

import java.util.Iterator;
import java.util.List;
import org.dcp.entities.symbol.SymbolIterator;
import org.dcp.entities.symbol.SymbolSequenceCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Compresses and reconstructs a real TP53 DNA fragment as unique DNA symbols. */
public final class DnaCompressionExample {

  public static final String TP53_FRAGMENT =
      "CTCAAAAGTCTAGAGCCACCGTCCAGGGAGCAGGTAGCTGCTGGGCTCCGGGGACACTTTGCGTTCGGGC"
          + "TGGGAGCGTGCTTTCCACGACGGTGACACGCTTCCCTGGATTGGCAGCCAGACTGCCTTCCGGGTCACTG"
          + "CCATGGAGGAGCCGCAGTCAGATCCTAGCGTCGAGCCCCCTCTGAGTCAGGAAACATTTTCAGACCTATG"
          + "GAAACTACTTCCTGAAAACAACGTTCTGTCCCCCTTGCCGTCCCAAGCAATGGATGATTTGATGCTGTCC"
          + "CCGGACGATATTGAACAATGGTTCACTGAAGACCCAGGTCCAGATGAAGCTCCCAGAATGCCAGAGGCTG"
          + "CTCCCCCCGTGGCCCCTGCACCAGCAGCTCCTACACCGGCGGCCCCTGCACCAGCCCCCTCCTGGCCCCT"
          + "GTCATCTTCTGTCCCTTCCCAGAAAACCTACCAGGGCAGCTACGGTTTCCGTCTGGGCTTCTTGCATTCT"
          + "GGGACAGCCA";

  private DnaCompressionExample() {}

  public static Iterable<DNASymbol> strand(final String dna) {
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

  public static String bases(final List<DNASymbol> symbols) {
    final StringBuilder builder = new StringBuilder(symbols.size());
    for (final DNASymbol symbol : symbols) {
      builder.append(symbol.base());
    }
    return builder.toString();
  }

  public static byte[] encode(final String dna) {
    final SymbolSequenceCodec<DNASymbol> codec = new SymbolSequenceCodec<>(DNASymbol::fromKey);
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    codec.writeTo(output, strand(dna));
    output.flushBits();
    return output.toByteArray();
  }

  public static String decode(final byte[] encoded) {
    final SymbolSequenceCodec<DNASymbol> codec = new SymbolSequenceCodec<>(DNASymbol::fromKey);
    return bases(codec.readFrom(new ByteArrayBitInputStream(encoded)));
  }

  public static void main(final String[] args) {
    final byte[] encoded = encode(TP53_FRAGMENT);
    final String decoded = decode(encoded);
    System.out.printf(
        "DNA TP53 fragment: %d bases -> %d bytes (%.1f%% of raw bases), roundtrip=%s%n",
        TP53_FRAGMENT.length(),
        encoded.length,
        100.0 * encoded.length / TP53_FRAGMENT.length(),
        TP53_FRAGMENT.equals(decoded));
  }
}

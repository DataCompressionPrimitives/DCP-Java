/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.entropy.ArithmeticCodingEngine;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Arithmetic token coder accepting caller-supplied per-position probability distributions.
 *
 * <p>The immutable hint supplies the number of tokens, alphabet size (at most 256 byte symbols) and
 * a stateless {@link TokenDistribution}. Distributions are normalized per position to a 4096-unit
 * frequency table with non-zero support for every positive-probability token. Memory use is
 * constant apart from one alphabet-sized frequency array per token position.
 */
public final class TokenArithmeticCodec implements BitStreamCodec<TokenArithmeticCodec.Hint> {

  private static final int SCALE_BITS = 12;
  private static final long TOTAL = 1L << SCALE_BITS;

  /** Caller-supplied token probability model. */
  public interface TokenDistribution {
    /**
     * Returns the unnormalized probability of {@code token} at sequence {@code position}.
     *
     * <p>Values must be finite and non-negative; all-zero distributions are rejected.
     */
    double probability(long position, int token);
  }

  /** Immutable token coding hint. */
  public static final class Hint {
    private final long tokenCount;
    private final int alphabetSize;
    private final TokenDistribution distribution;

    public Hint(
        final long tokenCount, final int alphabetSize, final TokenDistribution distribution) {
      if (tokenCount < 0) {
        throw new IllegalArgumentException(
            String.format("Token count must be non-negative: %d", tokenCount));
      }
      if (alphabetSize < 1 || alphabetSize > 256) {
        throw new IllegalArgumentException(
            String.format("Alphabet size must be in range 1-256: %d", alphabetSize));
      }
      if (distribution == null) {
        throw new IllegalArgumentException("Token distribution must not be null.");
      }
      this.tokenCount = tokenCount;
      this.alphabetSize = alphabetSize;
      this.distribution = distribution;
    }

    public long tokenCount() {
      return tokenCount;
    }

    public int alphabetSize() {
      return alphabetSize;
    }

    public TokenDistribution distribution() {
      return distribution;
    }
  }

  @Override
  public void encodeTo(final BitOutputStream output, final BitInputStream input, final Hint hint) {
    validate(output, input, hint);
    if (hint.tokenCount() == 0) return;
    final ArithmeticCodingEngine.Encoder encoder = new ArithmeticCodingEngine.Encoder(output);
    for (long position = 0; position < hint.tokenCount(); position++) {
      final int token = input.readByte() & 0xFF;
      if (token >= hint.alphabetSize()) {
        throw new IllegalArgumentException(
            String.format("Token %d exceeds alphabet size %d", token, hint.alphabetSize()));
      }
      final long[][] table = buildTable(hint, position);
      final long[] cumulative = table[0];
      final long[] frequencies = table[1];
      if (frequencies[token] == 0) {
        throw new IllegalArgumentException(
            String.format("Token %d has zero probability at position %d", token, position));
      }
      encoder.encode(cumulative[token], cumulative[token] + frequencies[token], TOTAL);
    }
    encoder.finish();
    new UnsignedInteger(0, 32).writeTo(output);
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Hint hint) {
    validate(output, input, hint);
    if (hint.tokenCount() == 0) return;
    final ArithmeticCodingEngine.Decoder decoder = new ArithmeticCodingEngine.Decoder(input);
    for (long position = 0; position < hint.tokenCount(); position++) {
      final long[][] table = buildTable(hint, position);
      final long[] cumulative = table[0];
      final long[] frequencies = table[1];
      final long value = decoder.value(TOTAL);
      int token = 0;
      while (token < hint.alphabetSize() - 1 && value >= cumulative[token] + frequencies[token]) {
        token++;
      }
      if (frequencies[token] == 0) {
        throw new IllegalArgumentException("Token arithmetic table has no symbol for value.");
      }
      decoder.update(cumulative[token], cumulative[token] + frequencies[token], TOTAL);
      output.writeByte(token);
    }
  }

  private static long[][] buildTable(final Hint hint, final long position) {
    final int alphabetSize = hint.alphabetSize();
    final double[] probabilities = new double[alphabetSize];
    double sum = 0.0;
    for (int token = 0; token < alphabetSize; token++) {
      final double probability = hint.distribution().probability(position, token);
      if (!Double.isFinite(probability) || probability < 0.0) {
        throw new IllegalArgumentException(
            String.format(
                "Invalid token probability at position %d token %d: %s",
                position, token, probability));
      }
      probabilities[token] = probability;
      sum += probability;
    }
    if (!(sum > 0.0)) {
      throw new IllegalArgumentException("Token distribution has zero total mass.");
    }
    final long[] frequencies = new long[alphabetSize];
    long total = 0;
    for (int token = 0; token < alphabetSize; token++) {
      if (probabilities[token] > 0.0) {
        frequencies[token] = Math.max(1L, Math.round(probabilities[token] / sum * TOTAL));
        total += frequencies[token];
      }
    }
    while (total > TOTAL) {
      int largest = 0;
      for (int token = 1; token < alphabetSize; token++) {
        if (frequencies[token] > frequencies[largest]) largest = token;
      }
      if (frequencies[largest] <= 1L) {
        throw new IllegalArgumentException("Unable to normalize token distribution.");
      }
      frequencies[largest]--;
      total--;
    }
    while (total < TOTAL) {
      int largest = 0;
      for (int token = 1; token < alphabetSize; token++) {
        if (frequencies[token] > frequencies[largest]) largest = token;
      }
      if (frequencies[largest] == 0L) {
        frequencies[largest] = 1L;
      } else {
        frequencies[largest]++;
      }
      total++;
    }
    final long[] cumulative = new long[alphabetSize];
    long running = 0;
    for (int token = 0; token < alphabetSize; token++) {
      cumulative[token] = running;
      running += frequencies[token];
    }
    return new long[][] {cumulative, frequencies};
  }

  private static void validate(
      final BitOutputStream output, final BitInputStream input, final Hint hint) {
    if (output == null || input == null) {
      throw new IllegalArgumentException("Output and input streams must not be null.");
    }
    if (hint == null) {
      throw new IllegalArgumentException("Token arithmetic hint must not be null.");
    }
  }
}

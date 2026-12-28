/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.learned;

/** Laplace-style latent entropy model whose scale comes from hyperprior side information. */
public final class LaplaceLatentEntropyModel implements LatentEntropyModel {

  private final int alphabetSize;
  private final double scale;

  public LaplaceLatentEntropyModel(final int alphabetSize, final double scale) {
    if (alphabetSize < 1) {
      throw new IllegalArgumentException("Alphabet size must be positive.");
    }
    if (!(scale > 0.0) || Double.isInfinite(scale) || Double.isNaN(scale)) {
      throw new IllegalArgumentException("Scale must be positive and finite.");
    }
    this.alphabetSize = alphabetSize;
    this.scale = scale;
  }

  public LaplaceLatentEntropyModel(final int alphabetSize, final LatentHyperprior hyperprior) {
    this(alphabetSize, hyperprior == null ? Double.NaN : hyperprior.scale());
  }

  @Override
  public int alphabetSize() {
    return alphabetSize;
  }

  @Override
  public double probability(final int symbol) {
    if (symbol < 0 || symbol >= alphabetSize) return 0.0;
    return Math.exp(-symbol / scale);
  }
}

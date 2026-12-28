/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.learned;

import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.Decimal;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Lightweight hyperprior side information: the scale of a Laplace latent residual model. */
public final class LatentHyperprior implements BitStreamSerializable<LatentHyperprior> {

  private final double scale;

  public LatentHyperprior(final double scale) {
    if (!(scale > 0.0) || Double.isInfinite(scale) || Double.isNaN(scale)) {
      throw new IllegalArgumentException("Hyperprior scale must be positive and finite.");
    }
    this.scale = scale;
  }

  public double scale() {
    return scale;
  }

  @Override
  public LatentHyperprior readFrom(final BitInputStream bitInputStream) {
    return new LatentHyperprior(new Decimal().readFrom(bitInputStream).doubleValue());
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new Decimal(scale).writeTo(bitOutputStream);
  }
}

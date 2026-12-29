/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.entropy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dcp.entities.entropy.LaplaceLatentEntropyModel;
import org.dcp.entities.entropy.LatentHyperprior;
import org.dcp.entities.entropy.LatentResidualCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class LearnedCompressionTest {

  @Test
  public void testLatentResidualAndHyperpriorRoundTrip() {
    final double[] predictions = {0.0, 0.5, -1.0, 2.0, 2.0, -0.25, 4.0, 4.0};
    final double[] latents = {0.05, 0.95, -1.02, 1.0, 3.2, -0.4, 4.0, 4.48};
    final double stepSize = 0.1;
    final LatentHyperprior hyperprior = new LatentHyperprior(2.0);
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    LatentResidualCodec.writeTo(output, latents, predictions, stepSize, hyperprior);
    output.flushBits();
    final byte[] encoded = output.toByteArray();
    final double[] decoded =
        LatentResidualCodec.readFrom(new ByteArrayBitInputStream(encoded), predictions);
    assertEquals(latents.length, decoded.length);
    for (int index = 0; index < latents.length; index++) {
      assertTrue(Math.abs(latents[index] - decoded[index]) <= stepSize / 2 + 1e-9);
    }
    final int[] residuals = LatentResidualCodec.quantizeResiduals(latents, predictions, stepSize);
    final double[] reconstructed =
        LatentResidualCodec.reconstruct(residuals, predictions, stepSize);
    for (int index = 0; index < latents.length; index++) {
      assertTrue(Math.abs(latents[index] - reconstructed[index]) <= stepSize / 2 + 1e-9);
    }
    assertTrue(encoded.length > 0);
  }

  @Test
  public void testPluggableLatentModelRoundTrip() {
    final double[] predictions = {0.0, 1.0, -2.0, 0.5};
    final double[] latents = {0.12, 0.88, -2.33, 0.49};
    final LaplaceLatentEntropyModel model = new LaplaceLatentEntropyModel(32, 1.5);
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    LatentResidualCodec.writeTo(output, latents, predictions, 0.1, model);
    output.flushBits();
    final double[] decoded =
        LatentResidualCodec.readFrom(
            new ByteArrayBitInputStream(output.toByteArray()), predictions, model);
    for (int index = 0; index < latents.length; index++) {
      assertTrue(Math.abs(latents[index] - decoded[index]) <= 0.05 + 1e-9);
    }
  }
}

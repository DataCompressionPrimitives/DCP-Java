/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.entropy;

/** Minimal entropy-model interface for quantized latent residuals. */
public interface LatentEntropyModel {

  int alphabetSize();

  double probability(int symbol);
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.learned;

import org.dcp.entities.entropy.ArithmeticCodingEngine;
import org.dcp.entities.lossy.ScalarQuantizer;
import org.dcp.entities.primitives.Decimal;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.util.ZigZagUtil;

/**
 * Minimal VAE-style latent residual coder: prediction residuals are scalar-quantized, zigzag-mapped
 * and arithmetic coded with a pluggable latent entropy model. Hyperprior scale side information is
 * serialized before the residual stream.
 */
public final class LatentResidualCodec {

  private static final int DEFAULT_ALPHABET_SIZE = 256;
  private static final double WEIGHT_SCALE = 1024.0;

  private LatentResidualCodec() {}

  public static int[] quantizeResiduals(
      final double[] latents, final double[] predictions, final double stepSize) {
    if (latents == null || predictions == null || latents.length != predictions.length) {
      throw new IllegalArgumentException("Latents and predictions must have equal length.");
    }
    final double[] residuals = new double[latents.length];
    for (int index = 0; index < latents.length; index++) {
      residuals[index] = latents[index] - predictions[index];
    }
    return ScalarQuantizer.quantize(residuals, stepSize);
  }

  public static double[] reconstruct(
      final int[] residuals, final double[] predictions, final double stepSize) {
    if (residuals == null || predictions == null || residuals.length != predictions.length) {
      throw new IllegalArgumentException("Residuals and predictions must have equal length.");
    }
    final double[] dequantized = ScalarQuantizer.dequantize(residuals, stepSize);
    final double[] result = new double[residuals.length];
    for (int index = 0; index < result.length; index++) {
      result[index] = predictions[index] + dequantized[index];
    }
    return result;
  }

  public static void writeTo(
      final BitOutputStream output,
      final double[] latents,
      final double[] predictions,
      final double stepSize,
      final LatentHyperprior hyperprior) {
    if (hyperprior == null) throw new IllegalArgumentException("Hyperprior must not be null.");
    if (!(stepSize > 0.0) || Double.isInfinite(stepSize)) {
      throw new IllegalArgumentException("Step size must be positive and finite.");
    }
    new Decimal(stepSize).writeTo(output);
    hyperprior.writeTo(output);
    writeResiduals(
        output,
        quantizeResiduals(latents, predictions, stepSize),
        new LaplaceLatentEntropyModel(DEFAULT_ALPHABET_SIZE, hyperprior));
  }

  public static void writeTo(
      final BitOutputStream output,
      final double[] latents,
      final double[] predictions,
      final double stepSize,
      final LatentEntropyModel model) {
    if (model == null) throw new IllegalArgumentException("Model must not be null.");
    if (!(stepSize > 0.0) || Double.isInfinite(stepSize)) {
      throw new IllegalArgumentException("Step size must be positive and finite.");
    }
    new Decimal(stepSize).writeTo(output);
    writeResiduals(output, quantizeResiduals(latents, predictions, stepSize), model);
  }

  public static double[] readFrom(final BitInputStream input, final double[] predictions) {
    if (predictions == null) throw new IllegalArgumentException("Predictions must not be null.");
    final double stepSize = new Decimal().readFrom(input).doubleValue();
    final LatentHyperprior hyperprior = new LatentHyperprior(1.0).readFrom(input);
    return readPredicted(
        input,
        predictions,
        stepSize,
        new LaplaceLatentEntropyModel(DEFAULT_ALPHABET_SIZE, hyperprior));
  }

  public static double[] readFrom(
      final BitInputStream input, final double[] predictions, final LatentEntropyModel model) {
    if (predictions == null || model == null) {
      throw new IllegalArgumentException("Predictions and model must not be null.");
    }
    final double stepSize = new Decimal().readFrom(input).doubleValue();
    return readPredicted(input, predictions, stepSize, model);
  }

  private static double[] readPredicted(
      final BitInputStream input,
      final double[] predictions,
      final double stepSize,
      final LatentEntropyModel model) {
    final int[] residuals = readResiduals(input, model);
    if (residuals.length != predictions.length) {
      throw new IllegalArgumentException("Latent residual count does not match predictions.");
    }
    return reconstruct(residuals, predictions, stepSize);
  }

  public static void writeResiduals(
      final BitOutputStream output, final int[] residuals, final LatentEntropyModel model) {
    if (residuals == null || model == null) {
      throw new IllegalArgumentException("Residuals and model must not be null.");
    }
    final long[] weights = normalizedWeights(model);
    long total = 0;
    for (final long weight : weights) total += weight;
    new UnsignedInteger(residuals.length, 32).writeTo(output);
    final ArithmeticCodingEngine.Encoder encoder = new ArithmeticCodingEngine.Encoder(output);
    for (final int residual : residuals) {
      final int symbol = ZigZagUtil.zigzagEncode(residual);
      if (symbol < 0 || symbol >= weights.length) {
        throw new IllegalArgumentException("Latent residual outside model alphabet: " + residual);
      }
      long cumulative = 0;
      for (int index = 0; index < symbol; index++) cumulative += weights[index];
      encoder.encode(cumulative, cumulative + weights[symbol], total);
    }
    encoder.finish();
    new UnsignedInteger(0, 32).writeTo(output);
  }

  public static int[] readResiduals(final BitInputStream input, final LatentEntropyModel model) {
    if (model == null) throw new IllegalArgumentException("Model must not be null.");
    final long countLong = new UnsignedInteger(32).readFrom(input).value();
    if (countLong < 0 || countLong > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Latent count out of range: %d", countLong));
    }
    final int count = (int) countLong;
    final int[] residuals = new int[count];
    if (count == 0) return residuals;
    final long[] weights = normalizedWeights(model);
    long total = 0;
    for (final long weight : weights) total += weight;
    final ArithmeticCodingEngine.Decoder decoder = new ArithmeticCodingEngine.Decoder(input);
    for (int index = 0; index < count; index++) {
      final long value = decoder.value(total);
      long cumulative = 0;
      int symbol = -1;
      for (int candidate = 0; candidate < weights.length; candidate++) {
        final long next = cumulative + weights[candidate];
        if (value < next) {
          symbol = candidate;
          decoder.update(cumulative, next, total);
          break;
        }
        cumulative = next;
      }
      if (symbol < 0) {
        throw new IllegalArgumentException("Latent entropy model failed to decode symbol.");
      }
      residuals[index] = ZigZagUtil.zigzagDecode(symbol);
    }
    return residuals;
  }

  private static long[] normalizedWeights(final LatentEntropyModel model) {
    final int alphabetSize = model.alphabetSize();
    if (alphabetSize < 1 || alphabetSize > (1 << 16)) {
      throw new IllegalArgumentException("Unsupported latent alphabet size: " + alphabetSize);
    }
    final long[] weights = new long[alphabetSize];
    long total = 0;
    for (int symbol = 0; symbol < alphabetSize; symbol++) {
      final double probability = model.probability(symbol);
      if (Double.isNaN(probability) || Double.isInfinite(probability) || probability < 0.0) {
        throw new IllegalArgumentException("Invalid latent probability for symbol: " + symbol);
      }
      final long weight = Math.max(1L, Math.round(probability * WEIGHT_SCALE));
      weights[symbol] = weight;
      total += weight;
    }
    if (total <= 0 || total > (1L << 40)) {
      throw new IllegalArgumentException("Latent model total weight out of range.");
    }
    return weights;
  }
}

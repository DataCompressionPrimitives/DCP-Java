/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.learned;

/**
 * Small quantized SIREN-style coordinate network demo.
 *
 * <p>Trains a sinusoidal single-hidden-layer network by deterministic gradient descent to fit
 * {@code sin(pi * x)} on {@code [-1, 1]}. The model can be evaluated at arbitrary coordinates and
 * its weights are rounded to byte-quantized values for a compact representation. No external ML
 * dependencies are required.
 */
public final class SirenCoordinateExample {

  private static final int HIDDEN = 16;
  private static final int EPOCHS = 1500;
  private static final double LEARNING_RATE = 0.05;
  private static final int TRAIN_SAMPLES = 65;

  private SirenCoordinateExample() {}

  /** Quantized trained model. */
  public static final class Model {
    private final byte[] inputWeights;
    private final byte[] inputBiases;
    private final byte[] outputWeights;
    private final double initialLoss;
    private final double finalLoss;

    private Model(
        final byte[] inputWeights,
        final byte[] inputBiases,
        final byte[] outputWeights,
        final double initialLoss,
        final double finalLoss) {
      this.inputWeights = inputWeights.clone();
      this.inputBiases = inputBiases.clone();
      this.outputWeights = outputWeights.clone();
      this.initialLoss = initialLoss;
      this.finalLoss = finalLoss;
    }

    public double evaluate(final double x) {
      double sum = 0.0;
      for (int neuron = 0; neuron < HIDDEN; neuron++) {
        sum +=
            dequantize(outputWeights[neuron])
                * Math.sin(dequantize(inputWeights[neuron]) * x + dequantize(inputBiases[neuron]));
      }
      return sum;
    }

    public double initialLoss() {
      return initialLoss;
    }

    public double finalLoss() {
      return finalLoss;
    }

    public int parameterCount() {
      return inputWeights.length + inputBiases.length + outputWeights.length;
    }
  }

  public static Model train() {
    final double[] inputWeights = new double[HIDDEN];
    final double[] inputBiases = new double[HIDDEN];
    final double[] outputWeights = new double[HIDDEN];
    for (int neuron = 0; neuron < HIDDEN; neuron++) {
      inputWeights[neuron] = Math.PI * (1.0 + (neuron % 4) * 0.5);
      inputBiases[neuron] = Math.sin(neuron * 1.7) * 0.5;
      outputWeights[neuron] = Math.cos(neuron * 0.9) / HIDDEN;
    }
    final double[] inputs = new double[TRAIN_SAMPLES];
    final double[] targets = new double[TRAIN_SAMPLES];
    for (int sample = 0; sample < TRAIN_SAMPLES; sample++) {
      inputs[sample] = -1.0 + 2.0 * sample / (TRAIN_SAMPLES - 1);
      targets[sample] = Math.sin(Math.PI * inputs[sample]);
    }
    final double initialLoss = loss(inputWeights, inputBiases, outputWeights, inputs, targets);
    final double[] inputGradient = new double[HIDDEN];
    final double[] biasGradient = new double[HIDDEN];
    final double[] outputGradient = new double[HIDDEN];
    for (int epoch = 0; epoch < EPOCHS; epoch++) {
      java.util.Arrays.fill(inputGradient, 0.0);
      java.util.Arrays.fill(biasGradient, 0.0);
      java.util.Arrays.fill(outputGradient, 0.0);
      for (int sample = 0; sample < TRAIN_SAMPLES; sample++) {
        final double x = inputs[sample];
        double prediction = 0.0;
        final double[] activations = new double[HIDDEN];
        for (int neuron = 0; neuron < HIDDEN; neuron++) {
          final double preActivation = inputWeights[neuron] * x + inputBiases[neuron];
          activations[neuron] = Math.sin(preActivation);
          prediction += outputWeights[neuron] * activations[neuron];
        }
        final double error = prediction - targets[sample];
        for (int neuron = 0; neuron < HIDDEN; neuron++) {
          outputGradient[neuron] += error * activations[neuron];
          final double derivative =
              outputWeights[neuron] * Math.cos(inputWeights[neuron] * x + inputBiases[neuron]);
          inputGradient[neuron] += error * derivative * x;
          biasGradient[neuron] += error * derivative;
        }
      }
      final double scale = LEARNING_RATE / TRAIN_SAMPLES;
      for (int neuron = 0; neuron < HIDDEN; neuron++) {
        outputWeights[neuron] -= scale * outputGradient[neuron];
        inputWeights[neuron] -= scale * inputGradient[neuron];
        inputBiases[neuron] -= scale * biasGradient[neuron];
      }
    }
    final double finalLoss = loss(inputWeights, inputBiases, outputWeights, inputs, targets);
    final byte[] quantizedInputWeights = new byte[HIDDEN];
    final byte[] quantizedInputBiases = new byte[HIDDEN];
    final byte[] quantizedOutputWeights = new byte[HIDDEN];
    for (int neuron = 0; neuron < HIDDEN; neuron++) {
      quantizedInputWeights[neuron] = quantize(inputWeights[neuron]);
      quantizedInputBiases[neuron] = quantize(inputBiases[neuron]);
      quantizedOutputWeights[neuron] = quantize(outputWeights[neuron]);
    }
    return new Model(
        quantizedInputWeights,
        quantizedInputBiases,
        quantizedOutputWeights,
        initialLoss,
        finalLoss);
  }

  public static void main(final String[] args) {
    final Model model = train();
    final double sample = model.evaluate(0.25);
    System.out.printf(
        "SIREN coordinate demo: parameters=%d loss %.6f -> %.6f f(0.25)=%.6f target=%.6f%n",
        model.parameterCount(),
        model.initialLoss(),
        model.finalLoss(),
        sample,
        Math.sin(Math.PI * 0.25));
  }

  private static double loss(
      final double[] inputWeights,
      final double[] inputBiases,
      final double[] outputWeights,
      final double[] inputs,
      final double[] targets) {
    double loss = 0.0;
    for (int sample = 0; sample < inputs.length; sample++) {
      double prediction = 0.0;
      for (int neuron = 0; neuron < HIDDEN; neuron++) {
        prediction +=
            outputWeights[neuron]
                * Math.sin(inputWeights[neuron] * inputs[sample] + inputBiases[neuron]);
      }
      final double error = prediction - targets[sample];
      loss += error * error;
    }
    return loss / inputs.length;
  }

  private static byte quantize(final double value) {
    final double clamped = Math.max(-1.5, Math.min(1.5, value));
    return (byte) Math.round((clamped + 1.5) / 3.0 * 255.0 - 128.0);
  }

  private static double dequantize(final byte value) {
    return (((value & 0xFF) + 128.0) / 255.0) * 3.0 - 1.5;
  }
}

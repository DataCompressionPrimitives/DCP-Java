/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.signal;

/**
 * 1D wavelet transforms using lifting schemes for even-length signals.
 *
 * <p>Supported filters are Haar, LeGall 5/3 (integer-friendly reversible lifting) and CDF 9/7
 * (lossy floating-point lifting with standard JPEG 2000 constants). Output is packed as
 * approximation coefficients followed by detail coefficients; inverse transforms accept that packed
 * layout and reconstruct the original signal.
 */
public final class DiscreteWaveletTransform {

  private static final double CDF97_ALPHA = -1.586134342059924;
  private static final double CDF97_BETA = -0.052980118572961;
  private static final double CDF97_GAMMA = 0.882911075530934;
  private static final double CDF97_DELTA = 0.443506852043971;
  private static final double CDF97_K = 1.230174104914001;

  private DiscreteWaveletTransform() {}

  public static double[] haarForward(final double[] input) {
    validateEven(input);
    final int half = input.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = input[2 * index];
      odd[index] = input[2 * index + 1] - even[index];
      even[index] += 0.5 * odd[index];
    }
    return pack(even, odd);
  }

  public static double[] haarInverse(final double[] transformed) {
    validateEven(transformed);
    final int half = transformed.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = transformed[index] - 0.5 * transformed[half + index];
      odd[index] = transformed[half + index] + even[index];
    }
    return unpack(even, odd);
  }

  public static double[] lift53Forward(final double[] input) {
    validateEven(input);
    final int half = input.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = input[2 * index];
      odd[index] = input[2 * index + 1];
    }
    for (int index = 0; index < half; index++) {
      odd[index] -= 0.5 * (even[index] + even[(index + 1) % half]);
    }
    for (int index = 0; index < half; index++) {
      even[index] += 0.25 * (odd[(index - 1 + half) % half] + odd[index]);
    }
    return pack(even, odd);
  }

  public static double[] lift53Inverse(final double[] transformed) {
    validateEven(transformed);
    final int half = transformed.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = transformed[index];
      odd[index] = transformed[half + index];
    }
    for (int index = 0; index < half; index++) {
      even[index] -= 0.25 * (odd[(index - 1 + half) % half] + odd[index]);
    }
    for (int index = 0; index < half; index++) {
      odd[index] += 0.5 * (even[index] + even[(index + 1) % half]);
    }
    return unpack(even, odd);
  }

  public static double[] lift97Forward(final double[] input) {
    validateEven(input);
    final int half = input.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = input[2 * index];
      odd[index] = input[2 * index + 1];
    }
    for (int index = 0; index < half; index++) {
      odd[index] += CDF97_ALPHA * (even[index] + even[(index + 1) % half]);
    }
    for (int index = 0; index < half; index++) {
      even[index] += CDF97_BETA * (odd[index] + odd[(index - 1 + half) % half]);
    }
    for (int index = 0; index < half; index++) {
      odd[index] += CDF97_GAMMA * (even[index] + even[(index + 1) % half]);
    }
    for (int index = 0; index < half; index++) {
      even[index] += CDF97_DELTA * (odd[index] + odd[(index - 1 + half) % half]);
    }
    for (int index = 0; index < half; index++) {
      even[index] /= CDF97_K;
      odd[index] *= CDF97_K;
    }
    return pack(even, odd);
  }

  public static double[] lift97Inverse(final double[] transformed) {
    validateEven(transformed);
    final int half = transformed.length / 2;
    final double[] even = new double[half];
    final double[] odd = new double[half];
    for (int index = 0; index < half; index++) {
      even[index] = transformed[index] * CDF97_K;
      odd[index] = transformed[half + index] / CDF97_K;
    }
    for (int index = 0; index < half; index++) {
      even[index] -= CDF97_DELTA * (odd[index] + odd[(index - 1 + half) % half]);
    }
    for (int index = 0; index < half; index++) {
      odd[index] -= CDF97_GAMMA * (even[index] + even[(index + 1) % half]);
    }
    for (int index = 0; index < half; index++) {
      even[index] -= CDF97_BETA * (odd[index] + odd[(index - 1 + half) % half]);
    }
    for (int index = 0; index < half; index++) {
      odd[index] -= CDF97_ALPHA * (even[index] + even[(index + 1) % half]);
    }
    return unpack(even, odd);
  }

  public static int[] haarForwardInt(final int[] input) {
    validateEvenInt(input);
    final int half = input.length / 2;
    final int[] even = new int[half];
    final int[] odd = new int[half];
    for (int index = 0; index < half; index++) {
      even[index] = input[2 * index];
      odd[index] = input[2 * index + 1] - even[index];
      even[index] += odd[index] >> 1;
    }
    return packInt(even, odd);
  }

  public static int[] haarInverseInt(final int[] transformed) {
    validateEvenInt(transformed);
    final int half = transformed.length / 2;
    final int[] even = new int[half];
    final int[] odd = new int[half];
    for (int index = 0; index < half; index++) {
      even[index] = transformed[index];
      odd[index] = transformed[half + index];
    }
    for (int index = 0; index < half; index++) {
      even[index] -= odd[index] >> 1;
    }
    for (int index = 0; index < half; index++) {
      odd[index] += even[index];
    }
    return unpackInt(even, odd);
  }

  public static int[] lift53ForwardInt(final int[] input) {
    validateEvenInt(input);
    final int half = input.length / 2;
    final int[] even = new int[half];
    final int[] odd = new int[half];
    for (int index = 0; index < half; index++) {
      even[index] = input[2 * index];
      odd[index] = input[2 * index + 1];
    }
    for (int index = 0; index < half; index++) {
      odd[index] -= (even[index] + even[(index + 1) % half]) >> 1;
    }
    for (int index = 0; index < half; index++) {
      even[index] += (odd[(index - 1 + half) % half] + odd[index] + 2) >> 2;
    }
    return packInt(even, odd);
  }

  public static int[] lift53InverseInt(final int[] transformed) {
    validateEvenInt(transformed);
    final int half = transformed.length / 2;
    final int[] even = new int[half];
    final int[] odd = new int[half];
    for (int index = 0; index < half; index++) {
      even[index] = transformed[index];
      odd[index] = transformed[half + index];
    }
    for (int index = 0; index < half; index++) {
      even[index] -= (odd[(index - 1 + half) % half] + odd[index] + 2) >> 2;
    }
    for (int index = 0; index < half; index++) {
      odd[index] += (even[index] + even[(index + 1) % half]) >> 1;
    }
    return unpackInt(even, odd);
  }

  private static double[] pack(final double[] even, final double[] odd) {
    final double[] result = new double[even.length + odd.length];
    System.arraycopy(even, 0, result, 0, even.length);
    System.arraycopy(odd, 0, result, even.length, odd.length);
    return result;
  }

  private static double[] unpack(final double[] even, final double[] odd) {
    final double[] result = new double[even.length + odd.length];
    for (int index = 0; index < even.length; index++) {
      result[2 * index] = even[index];
      result[2 * index + 1] = odd[index];
    }
    return result;
  }

  private static int[] packInt(final int[] even, final int[] odd) {
    final int[] result = new int[even.length + odd.length];
    System.arraycopy(even, 0, result, 0, even.length);
    System.arraycopy(odd, 0, result, even.length, odd.length);
    return result;
  }

  private static int[] unpackInt(final int[] even, final int[] odd) {
    final int[] result = new int[even.length + odd.length];
    for (int index = 0; index < even.length; index++) {
      result[2 * index] = even[index];
      result[2 * index + 1] = odd[index];
    }
    return result;
  }

  private static void validateEvenInt(final int[] input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    if ((input.length & 1) != 0) {
      throw new IllegalArgumentException(
          String.format("Wavelet transform length must be even: %d", input.length));
    }
  }

  private static void validateEven(final double[] input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    if ((input.length & 1) != 0) {
      throw new IllegalArgumentException(
          String.format("Wavelet transform length must be even: %d", input.length));
    }
  }
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.integrity;

import org.dcp.entities.Constants;

/**
 * Immutable configurable CRC engine for widths 1 through 32 bits.
 *
 * <p>Supports reflected and non-reflected input/output, arbitrary initial value and final XOR.
 * Polynomials may be supplied with or without the implicit top bit ({@code x^width}); for example,
 * FT8's 14-bit {@code 0x6757} and {@code 0x2757} normalize to the same polynomial. Instances are
 * stateless and thread-safe.
 */
public final class Crc {

  private final int width;
  private final long polynomial;
  private final long initialValue;
  private final boolean reflectInput;
  private final boolean reflectOutput;
  private final long xorOut;
  private final long mask;

  private Crc(
      final int width,
      final long polynomial,
      final long initialValue,
      final boolean reflectInput,
      final boolean reflectOutput,
      final long xorOut) {
    if (width < 1 || width > Constants.BITS_IN_AN_INT) {
      throw new IllegalArgumentException(
          String.format("CRC width must be in range 1-32: %d", width));
    }
    this.width = width;
    this.mask = width == Constants.BITS_IN_AN_INT ? 0xFFFFFFFFL : (1L << width) - 1L;
    if (polynomial < 0) {
      throw new IllegalArgumentException(
          String.format("CRC polynomial must be non-negative: %d", polynomial));
    }
    final long highBits = polynomial & ~mask;
    final long implicitTopBit = 1L << width;
    if (highBits != 0L && highBits != implicitTopBit) {
      throw new IllegalArgumentException(
          String.format(
              "CRC polynomial exceeds width %d (full top bit allowed): 0x%x", width, polynomial));
    }
    this.polynomial = polynomial & mask;
    if (this.polynomial == 0L) {
      throw new IllegalArgumentException("CRC polynomial must not be zero.");
    }
    validateValue(initialValue, "Initial value");
    validateValue(xorOut, "XOR out");
    this.initialValue = initialValue;
    this.reflectInput = reflectInput;
    this.reflectOutput = reflectOutput;
    this.xorOut = xorOut;
  }

  public static Crc of(
      final int width,
      final long polynomial,
      final long initialValue,
      final boolean reflectInput,
      final boolean reflectOutput,
      final long xorOut) {
    return new Crc(width, polynomial, initialValue, reflectInput, reflectOutput, xorOut);
  }

  /** Standard CRC-32/ISO-HDLC (IEEE) used by PNG and many container formats. */
  public static Crc crc32() {
    return new Crc(32, 0x04C11DB7L, 0xFFFFFFFFL, true, true, 0xFFFFFFFFL);
  }

  /**
   * FT8/FT4 CRC-14 with polynomial {@code 0x6757} (normalized low 14 bits {@code 0x2757}).
   *
   * <p>Use {@link #computeBits(byte[], int)} to hash the 77- or 82-bit source-encoded payload.
   */
  public static Crc ft8() {
    return new Crc(14, 0x6757L, 0L, false, false, 0L);
  }

  public int width() {
    return width;
  }

  public long polynomial() {
    return polynomial;
  }

  public long initialValue() {
    return initialValue;
  }

  public boolean reflectInput() {
    return reflectInput;
  }

  public boolean reflectOutput() {
    return reflectOutput;
  }

  public long xorOut() {
    return xorOut;
  }

  public long compute(final byte[] data) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    return compute(data, 0, data.length);
  }

  public long compute(final byte[] data, final int offset, final int length) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (offset < 0 || length < 0 || offset > data.length - length) {
      throw new IndexOutOfBoundsException(
          String.format(
              "Invalid CRC range. Offset: %d Length: %d Size: %d", offset, length, data.length));
    }
    long crc = initialValue;
    for (int index = 0; index < length; index++) {
      int current = data[offset + index] & 0xFF;
      if (reflectInput) {
        current = reverse(current, Constants.BITS_IN_A_BYTE);
      }
      for (int bit = Constants.BITS_IN_A_BYTE - 1; bit >= 0; bit--) {
        final long inputBit = (current >>> bit) & 1L;
        final long topBit = (crc >>> (width - 1)) & 1L;
        crc = (crc << 1) & mask;
        if ((topBit ^ inputBit) != 0L) {
          crc ^= polynomial;
        }
      }
    }
    if (reflectOutput) {
      crc = reverse(crc, width);
    }
    return (crc ^ xorOut) & mask;
  }

  /**
   * Computes the CRC over the first {@code bitLength} bits in MSB-first order.
   *
   * <p>This bit-oriented operation does not apply byte reflection; it is intended for protocols
   * such as FT8 whose payload length is not a whole number of bytes.
   */
  public long computeBits(final byte[] data, final int bitLength) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (bitLength < 0 || bitLength > data.length * Constants.BITS_IN_A_BYTE) {
      throw new IllegalArgumentException(
          String.format("Invalid CRC bit length. Bits: %d Bytes: %d", bitLength, data.length));
    }
    long crc = initialValue;
    for (int bitIndex = 0; bitIndex < bitLength; bitIndex++) {
      final int byteIndex = bitIndex / Constants.BITS_IN_A_BYTE;
      final int bitInByte = Constants.BITS_IN_A_BYTE - 1 - (bitIndex % Constants.BITS_IN_A_BYTE);
      final long inputBit = (data[byteIndex] >>> bitInByte) & 1L;
      final long topBit = (crc >>> (width - 1)) & 1L;
      crc = (crc << 1) & mask;
      if ((topBit ^ inputBit) != 0L) {
        crc ^= polynomial;
      }
    }
    return (crc ^ xorOut) & mask;
  }

  private void validateValue(final long value, final String name) {
    if (value < 0 || (value & ~mask) != 0L) {
      throw new IllegalArgumentException(
          String.format("%s does not fit in %d bits: %d", name, width, value));
    }
  }

  private static int reverse(final int value, final int bits) {
    int result = 0;
    for (int index = 0; index < bits; index++) {
      result = (result << 1) | ((value >>> index) & 1);
    }
    return result;
  }

  private static long reverse(final long value, final int bits) {
    long result = 0L;
    for (int index = 0; index < bits; index++) {
      result = (result << 1) | ((value >>> index) & 1L);
    }
    return result;
  }
}

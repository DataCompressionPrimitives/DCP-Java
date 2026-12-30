/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.codes;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/** Test helper for invoking streaming codecs with byte arrays. */
public final class CodecTestSupport {

  private CodecTestSupport() {}

  public static <H> byte[] encode(final BitStreamCodec<H> codec, final byte[] input, final H hint) {
    if (codec == null || input == null) {
      throw new IllegalArgumentException("Codec and input must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.encodeTo(output, new ByteArrayBitInputStream(input), hint);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    output.flushBits();
    return output.toByteArray();
  }

  public static <H> byte[] decode(
      final BitStreamCodec<H> codec, final byte[] encoded, final H hint) {
    if (codec == null || encoded == null) {
      throw new IllegalArgumentException("Codec and encoded data must not be null.");
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    try {
      codec.decodeFrom(new ByteArrayBitInputStream(encoded), output, hint);
    } catch (final IllegalStateException exception) {
      throw new IllegalArgumentException(exception.getMessage(), exception);
    }
    output.flushBits();
    return output.toByteArray();
  }

  public static byte[] encode(final BitStreamCodec<Long> codec, final byte[] input) {
    return encode(codec, input, Long.valueOf(input.length));
  }

  public static byte[] decode(
      final BitStreamCodec<Long> codec, final byte[] encoded, final long hint) {
    return decode(codec, encoded, Long.valueOf(hint));
  }

  public static byte[] decodeRaw(final BitStreamCodec<Long> codec, final byte[] encoded) {
    return decode(codec, encoded, (Long) null);
  }

  public static byte[] roundTrip(final BitStreamCodec<Long> codec, final byte[] input) {
    final byte[] encoded = encode(codec, input);
    return decode(codec, encoded, input.length);
  }

  public static void assertLosslessRoundTrip(final BitStreamCodec<Long> codec, final byte[] input) {
    assertLosslessRoundTrip(codec, input, codec.getClass().getSimpleName());
  }

  public static void assertLosslessRoundTrip(
      final BitStreamCodec<Long> codec, final byte[] input, final String message) {
    assertArrayEquals(message, input, roundTrip(codec, input));
  }

  public static void assertMaxAbsoluteError(
      final double[] expected, final double[] actual, final double epsilon) {
    assertMaxAbsoluteError(expected, actual, epsilon, "double reconstruction");
  }

  public static void assertMaxAbsoluteError(
      final double[] expected, final double[] actual, final double epsilon, final String message) {
    assertEquals(message + " length", expected.length, actual.length);
    assertTrue(message + " epsilon must be non-negative", epsilon >= 0.0);
    for (int index = 0; index < expected.length; index++) {
      if (Double.isNaN(expected[index]) && Double.isNaN(actual[index])) continue;
      final double error = Math.abs(expected[index] - actual[index]);
      assertTrue(
          message + " at index " + index + ": error " + error + " exceeds " + epsilon,
          error <= epsilon);
    }
  }

  public static void assertMaxAbsoluteError(
      final float[] expected, final float[] actual, final double epsilon) {
    assertMaxAbsoluteError(expected, actual, epsilon, "float reconstruction");
  }

  public static void assertMaxAbsoluteError(
      final float[] expected, final float[] actual, final double epsilon, final String message) {
    assertEquals(message + " length", expected.length, actual.length);
    assertTrue(message + " epsilon must be non-negative", epsilon >= 0.0);
    for (int index = 0; index < expected.length; index++) {
      if (Float.isNaN(expected[index]) && Float.isNaN(actual[index])) continue;
      final double error = Math.abs((double) expected[index] - (double) actual[index]);
      assertTrue(
          message + " at index " + index + ": error " + error + " exceeds " + epsilon,
          error <= epsilon);
    }
  }

  public static byte[] decodeTruncatedPrefix(
      final BitStreamCodec<Long> codec,
      final byte[] encoded,
      final int encodedPrefixLength,
      final int expectedDecodedLength) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encodedPrefixLength < 0 || encodedPrefixLength > encoded.length) {
      throw new IndexOutOfBoundsException(
          String.format(
              "Invalid encoded prefix length. Prefix: %d Size: %d",
              encodedPrefixLength, encoded.length));
    }
    return decode(codec, Arrays.copyOf(encoded, encodedPrefixLength), (long) expectedDecodedLength);
  }

  public static void assertTruncatedPrefixDecodable(
      final BitStreamCodec<Long> codec,
      final byte[] encoded,
      final int encodedPrefixLength,
      final byte[] expectedDecodedPrefix) {
    assertTruncatedPrefixDecodable(codec, encoded, encodedPrefixLength, expectedDecodedPrefix, "");
  }

  public static void assertTruncatedPrefixDecodable(
      final BitStreamCodec<Long> codec,
      final byte[] encoded,
      final int encodedPrefixLength,
      final byte[] expectedDecodedPrefix,
      final String message) {
    if (expectedDecodedPrefix == null) {
      throw new IllegalArgumentException("Expected decoded prefix must not be null.");
    }
    final byte[] decoded =
        decodeTruncatedPrefix(codec, encoded, encodedPrefixLength, expectedDecodedPrefix.length);
    assertArrayEquals(message, expectedDecodedPrefix, decoded);
  }
}

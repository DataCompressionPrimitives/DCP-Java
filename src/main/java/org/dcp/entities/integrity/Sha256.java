/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.integrity;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.dcp.entities.Constants;
import org.dcp.io.BitInputStream;

/** Stateless SHA-256 helpers for byte arrays and bounded bit streams. */
public final class Sha256 {

  public static final int DIGEST_BYTES = 32;
  private static final int BUFFER_BYTES = Constants.BYTES_IN_A_BUFFER;

  private Sha256() {}

  public static byte[] digest(final byte[] data) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    return digest(data, 0, data.length);
  }

  public static byte[] digest(final byte[] data, final int offset, final int length) {
    if (data == null) throw new IllegalArgumentException("Data must not be null.");
    if (offset < 0 || length < 0 || offset > data.length - length) {
      throw new IndexOutOfBoundsException(
          String.format(
              "Invalid SHA-256 range. Offset: %d Length: %d Size: %d",
              offset, length, data.length));
    }
    final MessageDigest digest = newDigest();
    digest.update(data, offset, length);
    return digest.digest();
  }

  /**
   * Streams exactly {@code length} bytes from input through SHA-256.
   *
   * <p>Memory use is bounded by an internal buffer; the input stream is consumed incrementally.
   */
  public static byte[] digest(final BitInputStream input, final long length) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    if (length < 0) {
      throw new IllegalArgumentException(
          String.format("SHA-256 length must be non-negative: %d", length));
    }
    final MessageDigest digest = newDigest();
    final byte[] buffer = new byte[BUFFER_BYTES];
    long remaining = length;
    while (remaining > 0) {
      final int chunk = (int) Math.min(buffer.length, remaining);
      try {
        input.readBytes(buffer, 0, chunk);
      } catch (final IllegalStateException exception) {
        throw new IllegalArgumentException("Truncated input for SHA-256.", exception);
      }
      digest.update(buffer, 0, chunk);
      remaining -= chunk;
    }
    return digest.digest();
  }

  public static String hex(final byte[] digest) {
    if (digest == null) throw new IllegalArgumentException("Digest must not be null.");
    final StringBuilder builder = new StringBuilder(digest.length * 2);
    for (final byte value : digest) {
      builder.append(Character.forDigit((value >>> 4) & 0xF, 16));
      builder.append(Character.forDigit(value & 0xF, 16));
    }
    return builder.toString();
  }

  /** Constant-time digest comparison. */
  public static boolean matches(final byte[] expected, final byte[] actual) {
    if (expected == null || actual == null) {
      throw new IllegalArgumentException("Digests must not be null.");
    }
    return MessageDigest.isEqual(expected, actual);
  }

  private static MessageDigest newDigest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (final NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable.", exception);
    }
  }
}

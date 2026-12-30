/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.radio;

/** APRS Base-91 telemetry/coordinate digit encoding using ASCII 33..123. */
public final class AprsBase91 {

  private static final int BASE = 91;
  private static final int MINIMUM_CHAR = 33;
  private static final int MAXIMUM_CHAR = 123;

  private AprsBase91() {}

  public static String encode(final long value, final int digits) {
    if (value < 0) throw new IllegalArgumentException("Base-91 value must be non-negative.");
    if (digits < 1 || digits > 10) {
      throw new IllegalArgumentException("Base-91 digits must be in range 1-10.");
    }
    long maximum = 1L;
    for (int index = 0; index < digits; index++) {
      if (maximum > Long.MAX_VALUE / BASE) {
        throw new IllegalArgumentException("Base-91 digit count is too large.");
      }
      maximum *= BASE;
    }
    if (value >= maximum) {
      throw new IllegalArgumentException("Value does not fit in requested Base-91 digits.");
    }
    final char[] characters = new char[digits];
    long remaining = value;
    for (int index = digits - 1; index >= 0; index--) {
      characters[index] = (char) (MINIMUM_CHAR + (int) (remaining % BASE));
      remaining /= BASE;
    }
    return new String(characters);
  }

  public static long decode(final String text) {
    if (text == null || text.isEmpty()) {
      throw new IllegalArgumentException("Base-91 text must not be null or empty.");
    }
    if (text.length() > 10) {
      throw new IllegalArgumentException("Base-91 text is too long.");
    }
    long value = 0L;
    for (int index = 0; index < text.length(); index++) {
      final int character = text.charAt(index);
      if (character < MINIMUM_CHAR || character > MAXIMUM_CHAR) {
        throw new IllegalArgumentException("Invalid Base-91 character: " + character);
      }
      final int digit = character - MINIMUM_CHAR;
      if (value > (Long.MAX_VALUE - digit) / BASE) {
        throw new IllegalArgumentException("Base-91 value overflows long.");
      }
      value = value * BASE + digit;
    }
    return value;
  }
}

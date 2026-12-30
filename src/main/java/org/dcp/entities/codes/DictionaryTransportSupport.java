/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import org.dcp.entities.integrity.Sha256;
import org.dcp.entities.specialized.RollingHash;

/**
 * HTTP header formatting, matching and rolling-hash coverage helpers for RFC 9842 shared
 * dictionaries.
 *
 * <p>All methods are stateless and allocate method-local rolling-hash state.
 */
public final class DictionaryTransportSupport {

  private DictionaryTransportSupport() {}

  /** Builds the {@code Available-Dictionary} value {@code :base64(sha256(dictionary)):}. */
  public static String availableDictionaryHeader(final byte[] dictionary) {
    if (dictionary == null) throw new IllegalArgumentException("Dictionary must not be null.");
    return ":" + Base64.getEncoder().encodeToString(Sha256.digest(dictionary)) + ":";
  }

  /** Returns whether an {@code Available-Dictionary} header carries the dictionary's digest. */
  public static boolean matchesAvailableDictionary(
      final String availableDictionaryHeader, final byte[] dictionary) {
    if (availableDictionaryHeader == null || dictionary == null) {
      throw new IllegalArgumentException("Header and dictionary must not be null.");
    }
    final String trimmed = availableDictionaryHeader.trim();
    if (trimmed.length() < 2
        || trimmed.charAt(0) != ':'
        || trimmed.charAt(trimmed.length() - 1) != ':') {
      return false;
    }
    try {
      final byte[] advertised =
          Base64.getDecoder().decode(trimmed.substring(1, trimmed.length() - 1));
      return Sha256.matches(Sha256.digest(dictionary), advertised);
    } catch (final IllegalArgumentException invalidBase64) {
      return false;
    }
  }

  /** Builds a simple {@code Use-As-Dictionary} header with a match pattern. */
  public static String useAsDictionaryHeader(final String matchPattern) {
    if (matchPattern == null || matchPattern.isEmpty()) {
      throw new IllegalArgumentException("Match pattern must not be null or empty.");
    }
    if (matchPattern.indexOf('"') >= 0) {
      throw new IllegalArgumentException("Match pattern must not contain quotes.");
    }
    return "match=\"" + matchPattern + "\"";
  }

  /** Checks whether a {@code Use-As-Dictionary} header matches the requested path. */
  public static boolean useAsDictionaryMatches(
      final String useAsDictionaryHeader, final String requestPath) {
    if (useAsDictionaryHeader == null || requestPath == null) {
      throw new IllegalArgumentException("Header and request path must not be null.");
    }
    final String pattern = parseMatch(useAsDictionaryHeader);
    if (pattern == null) return false;
    if (pattern.endsWith("*")) {
      return requestPath.startsWith(pattern.substring(0, pattern.length() - 1));
    }
    return requestPath.equals(pattern);
  }

  private static String parseMatch(final String header) {
    final int start = header.indexOf("match=\"");
    if (start < 0) return null;
    final int valueStart = start + "match=\"".length();
    final int end = header.indexOf('"', valueStart);
    if (end < 0) return null;
    return header.substring(valueStart, end);
  }

  /**
   * Estimates how much of {@code content} is covered by fixed-size rolling-hash windows present in
   * {@code dictionary}.
   */
  public static double dictionaryMatchRatio(final byte[] dictionary, final byte[] content) {
    if (dictionary == null || content == null) {
      throw new IllegalArgumentException("Dictionary and content must not be null.");
    }
    final int windowSize = 32;
    if (dictionary.length < windowSize || content.length < windowSize) return 0.0;
    final Set<Long> dictionaryHashes = new HashSet<>();
    final RollingHash rolling = new RollingHash(windowSize, 257L);
    for (int index = 0; index < windowSize; index++) rolling.append(dictionary[index]);
    dictionaryHashes.add(rolling.value());
    for (int index = windowSize; index < dictionary.length; index++) {
      dictionaryHashes.add(rolling.slide(dictionary[index - windowSize], dictionary[index]));
    }
    rolling.reset();
    for (int index = 0; index < windowSize; index++) rolling.append(content[index]);
    int matchedWindows = dictionaryHashes.contains(rolling.value()) ? 1 : 0;
    int totalWindows = 1;
    for (int index = windowSize; index < content.length; index++) {
      if (dictionaryHashes.contains(rolling.slide(content[index - windowSize], content[index]))) {
        matchedWindows++;
      }
      totalWindows++;
    }
    return (double) matchedWindows / (double) totalWindows;
  }
}

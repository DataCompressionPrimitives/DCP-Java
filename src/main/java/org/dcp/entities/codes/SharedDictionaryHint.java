/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import org.dcp.entities.integrity.Sha256;

/**
 * Immutable hint for RFC 9842 shared-dictionary codecs.
 *
 * <p>Holds a defensive copy of the raw external dictionary, the logical content length, and the
 * dictionary's SHA-256 digest used to validate {@code dcb}/{@code dcz} headers. Instances are
 * immutable and thread-safe.
 */
public final class SharedDictionaryHint {

  private final byte[] dictionary;
  private final byte[] digest;
  private final long contentLength;

  public SharedDictionaryHint(final byte[] dictionary, final long contentLength) {
    if (dictionary == null) {
      throw new IllegalArgumentException("Dictionary must not be null.");
    }
    if (contentLength < 0) {
      throw new IllegalArgumentException(
          String.format("Content length must be non-negative: %d", contentLength));
    }
    this.dictionary = dictionary.clone();
    this.digest = Sha256.digest(this.dictionary);
    this.contentLength = contentLength;
  }

  public byte[] dictionary() {
    return dictionary.clone();
  }

  public long contentLength() {
    return contentLength;
  }

  public byte[] digest() {
    return digest.clone();
  }

  long totalLength() {
    return Math.addExact((long) dictionary.length, contentLength);
  }

  byte[] dictionaryInternal() {
    return dictionary;
  }

  byte[] digestInternal() {
    return digest;
  }
}

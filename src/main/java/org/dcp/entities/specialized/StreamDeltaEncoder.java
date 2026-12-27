/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/** Streaming byte delta encoder/decoder using modulo-256 differences. */
public final class StreamDeltaEncoder {

  private StreamDeltaEncoder() {}

  public static byte[] encode(final byte[] input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final byte[] deltas = new byte[input.length];
    int previous = 0;
    for (int index = 0; index < input.length; index++) {
      final int current = input[index] & 0xFF;
      deltas[index] = (byte) ((current - previous) & 0xFF);
      previous = current;
    }
    return deltas;
  }

  public static byte[] decode(final byte[] deltas) {
    if (deltas == null) throw new IllegalArgumentException("Deltas must not be null.");
    final byte[] output = new byte[deltas.length];
    int previous = 0;
    for (int index = 0; index < deltas.length; index++) {
      previous = (previous + (deltas[index] & 0xFF)) & 0xFF;
      output[index] = (byte) previous;
    }
    return output;
  }
}

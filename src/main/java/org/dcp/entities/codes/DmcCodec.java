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
package org.dcp.entities.codes;

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Dynamic Markov Compression (DMC) codec for byte arrays.
 *
 * <p>An adaptive finite-state bit model is cloned when a state becomes sufficiently frequent, and
 * bits are arithmetic coded using the state's zero/one counts.
 */
public final class DmcCodec implements BitStreamCodec<Integer> {

  public DmcCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("DMC length hint must be non-negative.");
    }
    if (hint == 0) return;
    final Model model = new Model();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    for (int index = 0; index < hint; index++) {
      final int inputByte = bitInputStream.readByte() & 0xFF;
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        final int bit = (inputByte >>> bitIndex) & 1;
        final State state = model.current();
        final long zeroCount = state.zeroCount;
        final long total = state.zeroCount + state.oneCount;
        if (bit == 0) {
          encoder.encode(0, zeroCount, total);
        } else {
          encoder.encode(zeroCount, total, total);
        }
        model.afterBit(bit);
      }
    }
    encoder.finish();
    new UnsignedInteger(0, 32).writeTo(bitOutputStream);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("DMC length hint must be non-negative.");
    }
    if (hint == 0) return;
    final Model model = new Model();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    for (int byteIndex = 0; byteIndex < hint; byteIndex++) {
      int value = 0;
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        final State state = model.current();
        final long zeroCount = state.zeroCount;
        final long total = state.zeroCount + state.oneCount;
        final long symbolValue = decoder.value(total);
        final int bit;
        if (symbolValue < zeroCount) {
          bit = 0;
          decoder.update(0, zeroCount, total);
        } else {
          bit = 1;
          decoder.update(zeroCount, total, total);
        }
        model.afterBit(bit);
        value = (value << 1) | bit;
      }
      bitOutputStream.writeByte(value);
    }
  }

  private static final int CLONE_THRESHOLD = 1 << 9;
  private static final int MAXIMUM_STATES = 1 << 16;

  private static final class State {
    int zeroCount = 1;
    int oneCount = 1;
    int nextZero = 0;
    int nextOne = 0;
  }

  private static final class Model {
    final List<State> states = new ArrayList<>();
    int currentState = 0;
    int totalStates = 0;
    int lastBit = 0;

    Model() {
      states.add(new State());
      totalStates = 1;
    }

    State current() {
      return states.get(currentState);
    }

    void afterBit(final int bit) {
      final State state = states.get(currentState);
      if (bit == 0) {
        state.zeroCount++;
      } else {
        state.oneCount++;
      }
      final int previousState = currentState;
      final int nextStateIndex = (bit == 0) ? state.nextZero : state.nextOne;
      currentState = nextStateIndex;
      State nextState = states.get(currentState);
      if (nextState.zeroCount + nextState.oneCount >= CLONE_THRESHOLD) {
        if (totalStates < MAXIMUM_STATES) {
          final State clone = new State();
          clone.zeroCount = Math.max(1, nextState.zeroCount / 2);
          clone.oneCount = Math.max(1, nextState.oneCount / 2);
          clone.nextZero = nextState.nextZero;
          clone.nextOne = nextState.nextOne;
          nextState.zeroCount = Math.max(1, nextState.zeroCount - clone.zeroCount);
          nextState.oneCount = Math.max(1, nextState.oneCount - clone.oneCount);
          states.add(clone);
          final int cloneIndex = states.size() - 1;
          totalStates++;
          if (bit == 0) {
            states.get(previousState).nextZero = cloneIndex;
          } else {
            states.get(previousState).nextOne = cloneIndex;
          }
          currentState = cloneIndex;
        } else {
          nextState.zeroCount = (nextState.zeroCount + 1) >>> 1;
          nextState.oneCount = (nextState.oneCount + 1) >>> 1;
        }
      }
      lastBit = bit;
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeWithLengthHeader(new DmcCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeWithLengthHeader(new DmcCodec(), encoded);
  }
}

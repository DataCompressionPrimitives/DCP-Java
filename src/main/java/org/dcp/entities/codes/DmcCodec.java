/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.codes;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.channels.Channels;
import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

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
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, DmcCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, DmcCodec::decode);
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
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
    final Model model = new Model();
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    for (final byte inputByte : input) {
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
    BitUtil.writeUnsignedLong(bitOutputStream, 0, 32);
    bitOutputStream.flushBits();
    return byteArrayOutputStream.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final BitInputStream bitInputStream =
        new ChannelBitInputStream(Channels.newChannel(new ByteArrayInputStream(encoded)));
    final long length = BitUtil.readUnsignedLong(bitInputStream, 32);
    if (length < 0 || length > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Encoded length out of range. Length: %d", length));
    }
    if (length == 0) {
      return new byte[0];
    }
    final Model model = new Model();
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    for (int byteIndex = 0; byteIndex < output.length; byteIndex++) {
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
      output[byteIndex] = (byte) value;
    }
    return output;
  }
}

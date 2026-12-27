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
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ChannelBitInputStream;
import org.dcp.io.impl.ChannelBitOutputStream;
import org.dcp.util.BitUtil;

/**
 * Context Tree Weighting (CTW) style codec for byte arrays.
 *
 * <p>Bits are coded MSB-first using an adaptive binary context tree of depth {@code depth}. Each
 * node mixes a Krichevsky-Trofimov estimator with the weighted probability of its two children.
 */
public final class CtwCodec implements BitStreamCodec<Integer> {

  public CtwCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, CtwCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, CtwCodec::decode);
  }

  private static final double PROBABILITY_SCALE = 65536.0;
  private static final long BINARY_TOTAL = 65536L;

  private static final class Node {
    int zeroCount = 0;
    int oneCount = 0;
    double logKt = 0.0;
    double logPw = 0.0;
    Node childZero;
    Node childOne;
  }

  private static final class Model {
    final int depth;
    final Node root = new Node();
    final Node[] path;
    final int[] savedZero;
    final int[] savedOne;
    final double[] savedLogKt;
    final double[] savedLogPw;

    Model(final int depth) {
      this.depth = depth;
      this.path = new Node[depth + 1];
      this.savedZero = new int[depth + 1];
      this.savedOne = new int[depth + 1];
      this.savedLogKt = new double[depth + 1];
      this.savedLogPw = new double[depth + 1];
    }

    void preparePath(final long history) {
      path[0] = root;
      Node node = root;
      for (int depthIndex = 1; depthIndex <= depth; depthIndex++) {
        final int branch = (int) ((history >>> (depthIndex - 1)) & 1L);
        Node child = branch == 0 ? node.childZero : node.childOne;
        if (child == null) {
          child = new Node();
          if (branch == 0) {
            node.childZero = child;
          } else {
            node.childOne = child;
          }
        }
        path[depthIndex] = child;
        node = child;
      }
    }

    double candidateLogPw(final int bit) {
      savePath();
      applyUpdate(bit);
      final double result = root.logPw;
      restorePath();
      return result;
    }

    void commit(final int bit) {
      applyUpdate(bit);
    }

    private void savePath() {
      for (int depthIndex = 0; depthIndex <= depth; depthIndex++) {
        final Node node = path[depthIndex];
        savedZero[depthIndex] = node.zeroCount;
        savedOne[depthIndex] = node.oneCount;
        savedLogKt[depthIndex] = node.logKt;
        savedLogPw[depthIndex] = node.logPw;
      }
    }

    private void restorePath() {
      for (int depthIndex = 0; depthIndex <= depth; depthIndex++) {
        final Node node = path[depthIndex];
        node.zeroCount = savedZero[depthIndex];
        node.oneCount = savedOne[depthIndex];
        node.logKt = savedLogKt[depthIndex];
        node.logPw = savedLogPw[depthIndex];
      }
    }

    private void applyUpdate(final int bit) {
      for (int depthIndex = 0; depthIndex <= depth; depthIndex++) {
        final Node node = path[depthIndex];
        final int total = node.zeroCount + node.oneCount;
        final int oldCount = bit == 0 ? node.zeroCount : node.oneCount;
        node.logKt += Math.log(oldCount + 0.5) - Math.log(total + 1.0);
        if (bit == 0) {
          node.zeroCount++;
        } else {
          node.oneCount++;
        }
      }
      for (int depthIndex = depth; depthIndex >= 0; depthIndex--) {
        final Node node = path[depthIndex];
        if (depthIndex == depth) {
          node.logPw = node.logKt;
        } else {
          final double childZeroLogPw = node.childZero == null ? 0.0 : node.childZero.logPw;
          final double childOneLogPw = node.childOne == null ? 0.0 : node.childOne.logPw;
          node.logPw =
              logAddExp(Math.log(0.5) + node.logKt, Math.log(0.5) + childZeroLogPw + childOneLogPw);
        }
      }
    }
  }

  private static double logAddExp(final double first, final double second) {
    if (first == Double.NEGATIVE_INFINITY) return second;
    if (second == Double.NEGATIVE_INFINITY) return first;
    final double maximum = Math.max(first, second);
    return maximum + Math.log1p(Math.exp(-Math.abs(first - second)));
  }

  private static long scaledZeroProbability(final double beforeLogPw, final double zeroLogPw) {
    double probabilityZero = Math.exp(zeroLogPw - beforeLogPw);
    if (Double.isNaN(probabilityZero) || probabilityZero <= 0.0) {
      probabilityZero = 1.0 / PROBABILITY_SCALE;
    } else if (probabilityZero >= 1.0) {
      probabilityZero = 1.0 - (1.0 / PROBABILITY_SCALE);
    }
    long scaled = Math.round(probabilityZero * PROBABILITY_SCALE);
    if (scaled < 1) scaled = 1;
    if (scaled >= BINARY_TOTAL) scaled = BINARY_TOTAL - 1;
    return scaled;
  }

  public static byte[] encode(final byte[] input) {
    return encode(input, 8);
  }

  public static byte[] encode(final byte[] input, final int depth) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    if (depth < 1 || depth > 12) {
      throw new IllegalArgumentException(
          String.format("CTW depth must be in range 1-12. Depth: %d", depth));
    }
    final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
    final BitOutputStream bitOutputStream =
        new ChannelBitOutputStream(Channels.newChannel(byteArrayOutputStream));
    BitUtil.writeUnsignedLong(bitOutputStream, input.length, 32);
    if (input.length == 0) {
      bitOutputStream.flushBits();
      return byteArrayOutputStream.toByteArray();
    }
    BitUtil.writeUnsignedLong(bitOutputStream, depth, 8);
    final Model model = new Model(depth);
    final ArithmeticCodingEngine.Encoder encoder =
        new ArithmeticCodingEngine.Encoder(bitOutputStream);
    final long historyMask = (1L << depth) - 1;
    long history = 0;
    for (final byte inputByte : input) {
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        final int bit = (inputByte >>> bitIndex) & 1;
        model.preparePath(history);
        final double before = model.root.logPw;
        final double zeroAfter = model.candidateLogPw(0);
        model.candidateLogPw(1);
        final long zeroWeight = scaledZeroProbability(before, zeroAfter);
        if (bit == 0) {
          encoder.encode(0, zeroWeight, BINARY_TOTAL);
        } else {
          encoder.encode(zeroWeight, BINARY_TOTAL, BINARY_TOTAL);
        }
        model.commit(bit);
        history = ((history << 1) | bit) & historyMask;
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
    final int depth = (int) BitUtil.readUnsignedLong(bitInputStream, 8);
    if (depth < 1 || depth > 12) {
      throw new IllegalArgumentException(String.format("CTW depth out of range. Depth: %d", depth));
    }
    final Model model = new Model(depth);
    final ArithmeticCodingEngine.Decoder decoder =
        new ArithmeticCodingEngine.Decoder(bitInputStream);
    final byte[] output = new byte[(int) length];
    final long historyMask = (1L << depth) - 1;
    long history = 0;
    for (int byteIndex = 0; byteIndex < output.length; byteIndex++) {
      int value = 0;
      for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
        model.preparePath(history);
        final double before = model.root.logPw;
        final double zeroAfter = model.candidateLogPw(0);
        model.candidateLogPw(1);
        final long zeroWeight = scaledZeroProbability(before, zeroAfter);
        final long symbolValue = decoder.value(BINARY_TOTAL);
        final int bit;
        if (symbolValue < zeroWeight) {
          bit = 0;
          decoder.update(0, zeroWeight, BINARY_TOTAL);
        } else {
          bit = 1;
          decoder.update(zeroWeight, BINARY_TOTAL, BINARY_TOTAL);
        }
        model.commit(bit);
        history = ((history << 1) | bit) & historyMask;
        value = (value << 1) | bit;
      }
      output[byteIndex] = (byte) value;
    }
    return output;
  }
}

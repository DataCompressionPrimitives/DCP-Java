/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.examples.video;

import java.util.ArrayList;
import java.util.List;
import org.dcp.entities.codes.LzCodec;
import org.dcp.entities.codes.RangeCodec;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.entities.specialized.MotionPredictor;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * MP4-style GOP example encoding I, P and bidirectional B frames. Motion vectors come from {@link
 * MotionPredictor}; I frames use LZ and P/B residuals use range coding.
 */
public final class Mp4BpFrameExample {

  private static final int WIDTH = 32;
  private static final int HEIGHT = 32;
  private static final int FRAME_SIZE = WIDTH * HEIGHT;
  private static final int TYPE_I = 0;
  private static final int TYPE_P = 1;
  private static final int TYPE_B = 2;
  private static final byte[] MAGIC = {'D', 'C', 'P', 'M', 'P', '4', 'B', 'P', 1};
  private static final int NONE = 0xFFFFFFFF;

  private Mp4BpFrameExample() {}

  public static byte[] sampleFrame(final int frameIndex) {
    final byte[] frame = new byte[FRAME_SIZE];
    final int shiftX = frameIndex * 3;
    final int shiftY = frameIndex * 2;
    for (int y = 0; y < HEIGHT; y++) {
      for (int x = 0; x < WIDTH; x++) {
        final int sx = x + shiftX;
        final int sy = y + shiftY;
        final int checker = ((sx / 8) + (sy / 8)) & 1;
        final int value = checker == 0 ? 40 + (sx * 3 + sy * 2) % 120 : 180 + (sx + sy) % 50;
        frame[y * WIDTH + x] = (byte) (value & 0xFF);
      }
    }
    return frame;
  }

  public static byte[] encode(final List<byte[]> frames) {
    if (frames.size() % 4 != 0) {
      throw new IllegalArgumentException("Expected whole four-frame GOPs (I, B, B, P).");
    }
    for (final byte[] frame : frames) {
      if (frame == null || frame.length != FRAME_SIZE) {
        throw new IllegalArgumentException("Invalid frame dimensions.");
      }
    }
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    output.writeBytes(MAGIC);
    new UnsignedInteger(WIDTH, 16).writeTo(output);
    new UnsignedInteger(HEIGHT, 16).writeTo(output);
    new UnsignedInteger(frames.size(), 16).writeTo(output);
    int encodedFrameCount = 0;
    final List<byte[]> codingOrder = new ArrayList<>();
    for (int start = 0; start + 4 <= frames.size(); start += 4) {
      codingOrder.add(encodeI(frames.get(start), start, output));
      codingOrder.add(encodeP(frames.get(start + 3), frames.get(start), start, start + 3, output));
      codingOrder.add(
          encodeB(
              frames.get(start + 1),
              frames.get(start),
              frames.get(start + 3),
              start,
              start + 3,
              start + 1,
              output));
      codingOrder.add(
          encodeB(
              frames.get(start + 2),
              frames.get(start),
              frames.get(start + 3),
              start,
              start + 3,
              start + 2,
              output));
      encodedFrameCount += 4;
    }
    if (encodedFrameCount != frames.size() || codingOrder.size() != frames.size()) {
      throw new IllegalStateException("Frame count mismatch.");
    }
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] encodeI(
      final byte[] frame, final int displayIndex, final ByteArrayBitOutputStream output) {
    final byte[] payload = compressLz(frame);
    writeHeader(output, displayIndex, TYPE_I, 0, 0, 0, NONE, NONE, payload.length);
    output.writeBytes(payload);
    return frame;
  }

  private static byte[] encodeP(
      final byte[] current,
      final byte[] reference,
      final int referenceDisplayIndex,
      final int displayIndex,
      final ByteArrayBitOutputStream output) {
    final int[] motion = MotionPredictor.findBestTranslation(reference, current, WIDTH, HEIGHT, 4);
    final byte[] residual =
        MotionPredictor.residual(reference, current, WIDTH, HEIGHT, motion[0], motion[1]);
    final byte[] payload = compressRange(residual);
    writeHeader(
        output,
        displayIndex,
        TYPE_P,
        motion[0],
        motion[1],
        0,
        referenceDisplayIndex,
        NONE,
        payload.length);
    output.writeBytes(payload);
    return residual;
  }

  private static byte[] encodeB(
      final byte[] current,
      final byte[] pastReference,
      final byte[] futureReference,
      final int pastIndex,
      final int futureIndex,
      final int displayIndex,
      final ByteArrayBitOutputStream output) {
    final int[] pastMotion =
        MotionPredictor.findBestTranslation(pastReference, current, WIDTH, HEIGHT, 4);
    final int[] futureMotion =
        MotionPredictor.findBestTranslation(futureReference, current, WIDTH, HEIGHT, 4);
    final byte[] pastResidual =
        MotionPredictor.residual(
            pastReference, current, WIDTH, HEIGHT, pastMotion[0], pastMotion[1]);
    final byte[] futureResidual =
        MotionPredictor.residual(
            futureReference, current, WIDTH, HEIGHT, futureMotion[0], futureMotion[1]);
    final boolean usePast = absoluteSum(pastResidual) <= absoluteSum(futureResidual);
    final int[] motion = usePast ? pastMotion : futureMotion;
    final byte[] residual = usePast ? pastResidual : futureResidual;
    final byte[] payload = compressRange(residual);
    writeHeader(
        output,
        displayIndex,
        TYPE_B,
        motion[0],
        motion[1],
        usePast ? 0 : 1,
        pastIndex,
        futureIndex,
        payload.length);
    output.writeBytes(payload);
    return residual;
  }

  private static void writeHeader(
      final ByteArrayBitOutputStream output,
      final int displayIndex,
      final int type,
      final int dx,
      final int dy,
      final int referenceSelector,
      final int referenceA,
      final int referenceB,
      final int payloadLength) {
    new UnsignedInteger(displayIndex, 32).writeTo(output);
    new UnsignedInteger(type, 8).writeTo(output);
    new UnsignedInteger((dx + 128) & 0xFF, 8).writeTo(output);
    new UnsignedInteger((dy + 128) & 0xFF, 8).writeTo(output);
    new UnsignedInteger(referenceSelector & 0xFF, 8).writeTo(output);
    new UnsignedInteger(referenceA & 0xFFFFFFFFL, 32).writeTo(output);
    new UnsignedInteger(referenceB & 0xFFFFFFFFL, 32).writeTo(output);
    new UnsignedInteger(payloadLength, 32).writeTo(output);
  }

  public static List<byte[]> decode(final byte[] encoded) {
    final ByteArrayBitInputStream input = new ByteArrayBitInputStream(encoded);
    final byte[] magic = new byte[MAGIC.length];
    input.readBytes(magic, 0, magic.length);
    if (!java.util.Arrays.equals(MAGIC, magic)) {
      throw new IllegalArgumentException("Invalid MP4 BP example stream.");
    }
    final int width = (int) new UnsignedInteger(16).readFrom(input).value();
    final int height = (int) new UnsignedInteger(16).readFrom(input).value();
    final int frameCount = (int) new UnsignedInteger(16).readFrom(input).value();
    if (width != WIDTH || height != HEIGHT) {
      throw new IllegalArgumentException("Unexpected frame dimensions.");
    }
    final List<byte[]> decoded = new ArrayList<>();
    for (int index = 0; index < frameCount; index++) decoded.add(null);
    int decodedFrames = 0;
    while (decodedFrames < frameCount) {
      final int displayIndex = (int) new UnsignedInteger(32).readFrom(input).value();
      final int type = (int) new UnsignedInteger(8).readFrom(input).value();
      final int dx = (int) new UnsignedInteger(8).readFrom(input).value() - 128;
      final int dy = (int) new UnsignedInteger(8).readFrom(input).value() - 128;
      final int selector = (int) new UnsignedInteger(8).readFrom(input).value();
      final int refA = (int) new UnsignedInteger(32).readFrom(input).value();
      final int refB = (int) new UnsignedInteger(32).readFrom(input).value();
      final int payloadLength = (int) new UnsignedInteger(32).readFrom(input).value();
      final byte[] payload = new byte[payloadLength];
      input.readBytes(payload, 0, payloadLength);
      final byte[] frame;
      if (type == TYPE_I) {
        frame = decompressLz(payload, FRAME_SIZE);
      } else {
        final int referenceIndex = type == TYPE_P ? refA : (selector == 0 ? refA : refB);
        final byte[] reference = decoded.get(referenceIndex);
        if (reference == null) {
          throw new IllegalArgumentException("Reference frame has not been decoded yet.");
        }
        final byte[] residual = decompressRange(payload, FRAME_SIZE);
        frame = MotionPredictor.reconstruct(reference, residual, WIDTH, HEIGHT, dx, dy);
      }
      decoded.set(displayIndex, frame);
      decodedFrames++;
    }
    return decoded;
  }

  private static byte[] compressLz(final byte[] data) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new LzCodec().encodeTo(output, new ByteArrayBitInputStream(data), data.length);
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] decompressLz(final byte[] compressed, final int length) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new LzCodec().decodeFrom(new ByteArrayBitInputStream(compressed), output, length);
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] compressRange(final byte[] data) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().encodeTo(output, new ByteArrayBitInputStream(data), data.length);
    output.flushBits();
    return output.toByteArray();
  }

  private static byte[] decompressRange(final byte[] compressed, final int length) {
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    new RangeCodec().decodeFrom(new ByteArrayBitInputStream(compressed), output, length);
    output.flushBits();
    return output.toByteArray();
  }

  private static long absoluteSum(final byte[] values) {
    long sum = 0;
    for (final byte value : values) {
      final int signed = value;
      sum += Math.abs(signed);
    }
    return sum;
  }

  public static void main(final String[] args) {
    final List<byte[]> frames = new ArrayList<>();
    for (int frame = 0; frame < 8; frame++) frames.add(sampleFrame(frame));
    final byte[] encoded = encode(frames);
    final List<byte[]> decoded = decode(encoded);
    boolean exact = true;
    for (int index = 0; index < frames.size(); index++) {
      exact &= java.util.Arrays.equals(frames.get(index), decoded.get(index));
    }
    System.out.printf(
        "MP4-style GOP: %d frames (%d bytes raw) -> %d bytes, exact=%s%n",
        frames.size(), frames.size() * FRAME_SIZE, encoded.length, exact);
  }
}

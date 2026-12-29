/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.columnar;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.dcp.entities.columnar.AlpCodec;
import org.dcp.entities.columnar.ByteStreamSplit;
import org.dcp.entities.columnar.FrameOfReference;
import org.dcp.examples.PublicDatasetSupport;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class ColumnarPrimitivesTest {

  @Test
  public void testFrameOfReferenceOnSortedRealFixture() throws Exception {
    final byte[] wav = PublicDatasetSupport.readResource("/public/speech-commands/bed.wav");
    final int[] ints = new int[wav.length];
    for (int index = 0; index < wav.length; index++) ints[index] = wav[index] & 0xFF;
    Arrays.sort(ints);
    final ByteArrayBitOutputStream intOutput = new ByteArrayBitOutputStream();
    FrameOfReference.writeInts(intOutput, ints, 128);
    intOutput.flushBits();
    assertArrayEquals(
        ints, FrameOfReference.readInts(new ByteArrayBitInputStream(intOutput.toByteArray())));

    final long[] longs =
        new long[] {1000L, 1001L, 1001L, 1002L, 1005L, 1010L, 1_000_000L, 1_000_005L};
    final ByteArrayBitOutputStream longOutput = new ByteArrayBitOutputStream();
    FrameOfReference.writeLongs(longOutput, longs, 4);
    longOutput.flushBits();
    assertArrayEquals(
        longs, FrameOfReference.readLongs(new ByteArrayBitInputStream(longOutput.toByteArray())));

    final long[] negative = {-50L, -49L, -48L, -10L, 0L, 20L};
    final ByteArrayBitOutputStream negativeOutput = new ByteArrayBitOutputStream();
    FrameOfReference.writeLongs(negativeOutput, negative, 0);
    negativeOutput.flushBits();
    assertArrayEquals(
        negative,
        FrameOfReference.readLongs(new ByteArrayBitInputStream(negativeOutput.toByteArray())));
  }

  @Test
  public void testByteStreamSplitRoundTrip() {
    final float[] floats = {0.0f, -0.0f, 1.5f, Float.NaN, Float.POSITIVE_INFINITY, -12.25f};
    final ByteArrayBitOutputStream floatOutput = new ByteArrayBitOutputStream();
    ByteStreamSplit.writeFloats(floatOutput, floats);
    floatOutput.flushBits();
    final float[] decodedFloats =
        ByteStreamSplit.readFloats(new ByteArrayBitInputStream(floatOutput.toByteArray()));
    assertEquals(floats.length, decodedFloats.length);
    for (int index = 0; index < floats.length; index++) {
      assertEquals(
          Float.floatToRawIntBits(floats[index]), Float.floatToRawIntBits(decodedFloats[index]));
    }
    final double[] doubles = {0.0, -0.0, Math.PI, Double.NaN, Double.NEGATIVE_INFINITY, 42.125};
    final ByteArrayBitOutputStream doubleOutput = new ByteArrayBitOutputStream();
    ByteStreamSplit.writeDoubles(doubleOutput, doubles);
    doubleOutput.flushBits();
    final double[] decodedDoubles =
        ByteStreamSplit.readDoubles(new ByteArrayBitInputStream(doubleOutput.toByteArray()));
    for (int index = 0; index < doubles.length; index++) {
      assertEquals(
          Double.doubleToRawLongBits(doubles[index]),
          Double.doubleToRawLongBits(decodedDoubles[index]));
    }
  }

  @Test
  public void testAlpLosslessRoundTrip() {
    final double[] doubles = {
      12.34, 56.78, -0.0, 100.0, Double.NaN, Double.POSITIVE_INFINITY, 0.0001
    };
    final ByteArrayBitOutputStream doubleOutput = new ByteArrayBitOutputStream();
    AlpCodec.writeDoubles(doubleOutput, doubles);
    doubleOutput.flushBits();
    final double[] decodedDoubles =
        AlpCodec.readDoubles(new ByteArrayBitInputStream(doubleOutput.toByteArray()));
    for (int index = 0; index < doubles.length; index++) {
      assertEquals(
          Double.doubleToRawLongBits(doubles[index]),
          Double.doubleToRawLongBits(decodedDoubles[index]));
    }
    final float[] floats = {1.25f, -3.5f, 0.0f, 100000.0f, Float.NaN, Float.NEGATIVE_INFINITY};
    final ByteArrayBitOutputStream floatOutput = new ByteArrayBitOutputStream();
    AlpCodec.writeFloats(floatOutput, floats);
    floatOutput.flushBits();
    final float[] decodedFloats =
        AlpCodec.readFloats(new ByteArrayBitInputStream(floatOutput.toByteArray()));
    for (int index = 0; index < floats.length; index++) {
      assertEquals(
          Float.floatToRawIntBits(floats[index]), Float.floatToRawIntBits(decodedFloats[index]));
    }
  }
}

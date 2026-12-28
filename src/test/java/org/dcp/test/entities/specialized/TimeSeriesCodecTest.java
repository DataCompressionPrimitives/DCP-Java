/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities.specialized;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.dcp.entities.specialized.TimeSeriesCodec;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;
import org.junit.Test;

public class TimeSeriesCodecTest {

  @Test
  public void testDeltaOfDeltaRoundTripAndStream() {
    final long[] values = {1000, 1100, 1210, 1330, 1450, 1700, 1800, 1800, 1950};
    final long[] deltaOfDelta = TimeSeriesCodec.deltaOfDelta(values);
    assertArrayEquals(values, TimeSeriesCodec.inverseDeltaOfDelta(deltaOfDelta));
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    TimeSeriesCodec.writeDeltaOfDelta(output, values);
    output.flushBits();
    assertArrayEquals(
        values,
        TimeSeriesCodec.readDeltaOfDelta(new ByteArrayBitInputStream(output.toByteArray())));
    assertArrayEquals(new long[0], TimeSeriesCodec.deltaOfDelta(new long[0]));
  }

  @Test
  public void testXorDoubleCodingRoundTrip() {
    final double[] values = {
      0.0,
      -0.0,
      1.5,
      1.5,
      Math.PI,
      -Math.E,
      Double.MIN_VALUE,
      Double.MAX_VALUE,
      Double.POSITIVE_INFINITY,
      Double.NaN,
      42.0,
      42.0
    };
    final ByteArrayBitOutputStream output = new ByteArrayBitOutputStream();
    TimeSeriesCodec.writeXorDoubles(output, values);
    output.flushBits();
    final double[] decoded =
        TimeSeriesCodec.readXorDoubles(new ByteArrayBitInputStream(output.toByteArray()));
    assertEquals(values.length, decoded.length);
    for (int index = 0; index < values.length; index++) {
      assertEquals(
          Double.doubleToRawLongBits(values[index]), Double.doubleToRawLongBits(decoded[index]));
    }
    final ByteArrayBitOutputStream empty = new ByteArrayBitOutputStream();
    TimeSeriesCodec.writeXorDoubles(empty, new double[0]);
    empty.flushBits();
    assertEquals(
        0, TimeSeriesCodec.readXorDoubles(new ByteArrayBitInputStream(empty.toByteArray())).length);
  }
}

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

import org.dcp.entities.bit.Bit;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Shared 32-bit arithmetic coding engine for multi-symbol and binary codecs. */
final class ArithmeticCodingEngine {

  static final long MASK = (1L << 32) - 1;
  static final long HALF = 1L << 31;
  static final long QUARTER = 1L << 30;
  static final long THREE_QUARTERS = QUARTER * 3;

  private ArithmeticCodingEngine() {}

  static final class Encoder {
    private final BitOutputStream bitOutputStream;
    private long low = 0;
    private long high = MASK;
    private int pendingBits = 0;

    Encoder(final BitOutputStream bitOutputStream) {
      this.bitOutputStream = bitOutputStream;
    }

    void encode(final long symbolLow, final long symbolHigh, final long total) {
      final long range = high - low + 1;
      final long newLow = low + (range * symbolLow) / total;
      final long newHigh = low + (range * symbolHigh) / total - 1;
      low = newLow;
      high = newHigh;
      while (true) {
        if (high < HALF) {
          outputBit(false);
          outputPendingBits(true);
        } else if (low >= HALF) {
          outputBit(true);
          outputPendingBits(false);
          low -= HALF;
          high -= HALF;
        } else if (low >= QUARTER && high < THREE_QUARTERS) {
          pendingBits++;
          low -= QUARTER;
          high -= QUARTER;
        } else {
          break;
        }
        low = (low << 1) & MASK;
        high = ((high << 1) | 1) & MASK;
      }
    }

    void finish() {
      pendingBits++;
      if (low < QUARTER) {
        outputBit(false);
        outputPendingBits(true);
      } else {
        outputBit(true);
        outputPendingBits(false);
      }
    }

    private void outputPendingBits(final boolean bitValue) {
      for (int pending = 0; pending < pendingBits; pending++) {
        outputBit(bitValue);
      }
      pendingBits = 0;
    }

    private void outputBit(final boolean bitValue) {
      bitOutputStream.writeBit(bitValue ? Bit.TRUE : Bit.FALSE);
    }
  }

  static final class Decoder {
    private final BitInputStream bitInputStream;
    private long low = 0;
    private long high = MASK;
    private long code = 0;

    Decoder(final BitInputStream bitInputStream) {
      this.bitInputStream = bitInputStream;
      for (int bitIter = 0; bitIter < 32; bitIter++) {
        code = ((code << 1) | bitInputStream.readBit().intValue()) & MASK;
      }
    }

    long value(final long total) {
      final long range = high - low + 1;
      return (((code - low + 1) * total) - 1) / range;
    }

    void update(final long symbolLow, final long symbolHigh, final long total) {
      final long range = high - low + 1;
      final long newLow = low + (range * symbolLow) / total;
      final long newHigh = low + (range * symbolHigh) / total - 1;
      low = newLow;
      high = newHigh;
      while (true) {
        if (high < HALF) {
          // No offset adjustment needed.
        } else if (low >= HALF) {
          low -= HALF;
          high -= HALF;
          code -= HALF;
        } else if (low >= QUARTER && high < THREE_QUARTERS) {
          low -= QUARTER;
          high -= QUARTER;
          code -= QUARTER;
        } else {
          break;
        }
        low = (low << 1) & MASK;
        high = ((high << 1) | 1) & MASK;
        code = ((code << 1) | bitInputStream.readBit().intValue()) & MASK;
      }
    }
  }
}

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
package org.dcp.test.entities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.fail;

import java.math.BigInteger;
import org.dcp.entities.bit.Bit;
import org.dcp.entities.bit.BitBuffer;
import org.junit.Test;

public class BitBufferTest {

  @Test
  public void testBasicFunctionality() {
    final int sizeInBits = 20;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "00000000000000000000");
  }

  @Test
  public void testSet() {
    final int sizeInBits = 20;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "00000000000000000000");
    for (int bitIter = 0; bitIter < (sizeInBits / 2); ++bitIter) {
      bitBuffer.setBit(bitIter, Bit.TRUE);
    }
    assertEquals(bitBuffer.toString(), "11111111110000000000");
  }

  @Test
  public void testSetAndClear() {
    final BitBuffer bitBuffer = new BitBuffer(8);
    for (int bitIter = 0; bitIter < 8; ++bitIter) {
      bitBuffer.setBit(bitIter, Bit.TRUE);
    }
    assertEquals(bitBuffer.toString(), "11111111");
    bitBuffer.setBit(3, Bit.FALSE);
    bitBuffer.setBit(7, Bit.FALSE);
    assertEquals(bitBuffer.toString(), "11101110");
    bitBuffer.setBit(0, Bit.FALSE);
    assertEquals(bitBuffer.toString(), "01101110");
  }

  @Test
  public void testOutOfBounds() {
    final BitBuffer bitBuffer = new BitBuffer(8);
    try {
      bitBuffer.getBit(-1);
      fail("Should throw IndexOutOfBoundsException for negative index");
    } catch (IndexOutOfBoundsException expected) {
      // Good
    }
    try {
      bitBuffer.setBit(-1, Bit.TRUE);
      fail("Should throw IndexOutOfBoundsException for negative index");
    } catch (IndexOutOfBoundsException expected) {
      // Good
    }
    try {
      bitBuffer.getBit(8);
      fail("Should throw IndexOutOfBoundsException for out of range index");
    } catch (IndexOutOfBoundsException expected) {
      // Good
    }
  }

  @Test
  public void testExtendFunctionality() {
    final int sizeInBits = 20;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "00000000000000000000");
    for (int bitIter = 0; bitIter < sizeInBits; ++bitIter) {
      bitBuffer.setBit(bitIter, Bit.valueOf(bitIter & 1));
    }
    assertEquals(bitBuffer.toString(), "01010101010101010101");
    final int newsizeInBits = 24;
    final BitBuffer bitBufferExtended = new BitBuffer(bitBuffer, newsizeInBits);
    assertEquals(bitBufferExtended.toString(), "010101010101010101010000");
  }

  @Test
  public void testTruncateFunctionality() {
    final int sizeInBits = 20;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "00000000000000000000");
    for (int bitIter = 0; bitIter < sizeInBits; ++bitIter) {
      bitBuffer.setBit(bitIter, Bit.valueOf(bitIter & 1));
    }
    assertEquals(bitBuffer.toString(), "01010101010101010101");
    final int newsizeInBits = 4;
    final BitBuffer bitBufferShrunk = new BitBuffer(bitBuffer, newsizeInBits);
    assertEquals(bitBufferShrunk.toString(), "0101");
  }

  @Test
  public void testSliceFunctionality() {
    final int sizeInBits = 20;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "00000000000000000000");
    for (int bitIter = 0; bitIter < sizeInBits; ++bitIter) {
      bitBuffer.setBit(bitIter, Bit.valueOf(bitIter & 1));
    }
    assertEquals(bitBuffer.toString(), "01010101010101010101");
    final BitBuffer bitBufferSlice = bitBuffer.subBuffer(0, sizeInBits);
    assertNotEquals(bitBufferSlice, bitBuffer);
    assertEquals(bitBufferSlice.toString(), bitBuffer.toString());
    final BitBuffer bitBufferSliceSmall = bitBuffer.subBuffer(2, 10);
    assertEquals(bitBufferSliceSmall.toString(), "01010101");
  }

  @Test
  public void testAppendFunctionality() {
    final int sizeInBits = 4;
    final BitBuffer bitBuffer = new BitBuffer(sizeInBits);
    assertEquals(bitBuffer.toString(), "0000");
    assertEquals(bitBuffer.append(new BitBuffer("11")).toString(), "000011");
  }

  @Test
  public void testReadStringFunctionality() {
    final String integerToString = Long.toBinaryString(32);
    final BitBuffer bitBuffer = new BitBuffer(integerToString);
    assertEquals(bitBuffer.toString(), "100000");
    final String negativeIntegerToString = Long.toBinaryString(-32);
    final BitBuffer negBitBuffer = new BitBuffer(negativeIntegerToString);
    assertEquals(
        negBitBuffer.toString(),
        "1111111111111111111111111111111111111111111111111111111111100000");
    final BitBuffer bigBitBuffer =
        new BitBuffer(
            new BigInteger(
                    "12345678901234567890123456789012345678901234567890123456789012345678901234567890")
                .toString(2));
    assertEquals(
        bigBitBuffer.toString(),
        "11010101001111010001110101000100011110010110110001111000010001010001111001100011010110110010010011010001011010000001001011111110001010101101101011010101010000100011101110010110010100111110001010010111010110011001111111100011001011011001110001111110000101011010010");
  }
}

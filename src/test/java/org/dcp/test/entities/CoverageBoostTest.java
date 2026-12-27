/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.test.entities;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.NoSuchElementException;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.entities.codes.NgramCodec;
import org.dcp.entities.codes.PpmCodec;
import org.dcp.entities.codes.RoaringBitmap;
import org.dcp.entities.iterator.InterleavingIterator;
import org.dcp.entities.iterator.SlurmIterator;
import org.dcp.entities.iterator.ZigZagIterator;
import org.dcp.entities.symbol.VariableNameCodec;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.MockBitInputStream;
import org.dcp.io.impl.MockBitOutputStream;
import org.junit.Test;

public class CoverageBoostTest {

  @Test
  public void testInterleavingIteratorBranches() {
    try {
      new InterleavingIterator<Integer>(0, Arrays.asList(1));
      fail("chunk size 0 rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new InterleavingIterator<Integer>(1, (Iterable<Integer>[]) null);
      fail("null sources rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new InterleavingIterator<Integer>(1, Arrays.asList(1), null);
      fail("null source rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new InterleavingIterator<Integer>(1, (java.util.List<Iterable<Integer>>) null);
      fail("null list rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final InterleavingIterator<Integer> empty =
        new InterleavingIterator<>(1, new java.util.ArrayList<Iterable<Integer>>());
    assertFalse(empty.hasNext());
    try {
      empty.next();
      fail("exhausted interleaving iterator rejected");
    } catch (NoSuchElementException expected) {
      // Good
    }
    final InterleavingIterator<Integer> fromList =
        new InterleavingIterator<>(2, Arrays.asList(Arrays.asList(1, 2), Arrays.asList(3)));
    assertTrue(fromList.hasNext());
    assertEquals(Integer.valueOf(1), fromList.next());
    assertEquals(Integer.valueOf(2), fromList.next());
    assertEquals(Integer.valueOf(3), fromList.next());
    assertFalse(fromList.hasNext());
  }

  @Test
  public void testSlurmAndZigZagBranches() {
    try {
      new SlurmIterator(-1);
      fail("negative size rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new SlurmIterator(6, 0);
      fail("zero stride rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      new SlurmIterator(6, 2);
      fail("non-coprime stride rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final SlurmIterator single = new SlurmIterator(1);
    assertTrue(single.hasNext());
    assertEquals(Integer.valueOf(0), single.next());
    assertFalse(single.hasNext());
    try {
      single.next();
      fail("exhausted slurm iterator rejected");
    } catch (NoSuchElementException expected) {
      // Good
    }

    try {
      new ZigZagIterator(-1);
      fail("negative limit rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final ZigZagIterator zero = new ZigZagIterator(0);
    assertFalse(zero.hasNext());
    try {
      zero.next();
      fail("exhausted zigzag iterator rejected");
    } catch (NoSuchElementException expected) {
      // Good
    }
  }

  @Test
  public void testRoaringIteratorAndEqualsBranches() {
    final RoaringBitmap bitmap = new RoaringBitmap();
    bitmap.add(1);
    bitmap.add(66000);
    final java.util.Iterator<Integer> iterator = bitmap.iterator();
    final java.util.List<Integer> seen = new java.util.ArrayList<>();
    while (iterator.hasNext()) {
      seen.add(iterator.next());
    }
    assertEquals(Arrays.asList(1, 66000), seen);
    assertTrue(bitmap.equals(bitmap));
    assertFalse(bitmap.equals(null));
    assertFalse(bitmap.equals("bitmap"));
    final RoaringBitmap same = new RoaringBitmap();
    same.add(66000);
    same.add(1);
    assertTrue(bitmap.equals(same));
    same.remove(1);
    assertFalse(bitmap.equals(same));
  }

  @Test
  public void testRescalingContexts() {
    final byte[] repeated = new byte[20000];
    Arrays.fill(repeated, (byte) 'x');
    assertArrayEquals(repeated, PpmCodec.decode(PpmCodec.encode(repeated)));
    assertArrayEquals(repeated, NgramCodec.decode(NgramCodec.encode(repeated)));
    final byte[] text = "aaaaabbbbcccdde".getBytes(StandardCharsets.UTF_8);
    assertArrayEquals(text, VariableNameCodec.decode(VariableNameCodec.encode(text)));
    assertArrayEquals(text, PpmCodec.decode(PpmCodec.encode(text)));
  }

  @Test
  public void testBitStreamCodecSupportBranches() {
    final BitOutputStream output = new MockBitOutputStream();
    BitStreamCodecSupport.writeUnsigned(output, 5, 8);
    BitStreamCodecSupport.writeUnsigned(output, Long.MAX_VALUE, 64);
    BitStreamCodecSupport.writeSigned(output, -7, 8);
    BitStreamCodecSupport.writeBytes(output, new byte[] {1, 2});
    final BitInputStream input = new MockBitInputStream(output.toString());
    assertEquals(5, BitStreamCodecSupport.readUnsigned(input, 8));
    assertEquals(Long.MAX_VALUE, BitStreamCodecSupport.readUnsigned(input, 64));
    assertEquals(-7, BitStreamCodecSupport.readSigned(input, 8));
    assertArrayEquals(new byte[] {1, 2}, BitStreamCodecSupport.readBytes(input, 2));
    try {
      BitStreamCodecSupport.readBytes(input, -1);
      fail("negative byte count rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
  }

  @Test
  public void testByteArrayCodecAdapterBranches() {
    final BitInputStream source = new MockBitInputStream("00000101");
    final BitOutputStream encoded = new MockBitOutputStream();
    try {
      ByteArrayCodecAdapter.encodeTo(encoded, source, -1, value -> value);
      fail("negative hint rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final BitOutputStream encodedValid = new MockBitOutputStream();
    ByteArrayCodecAdapter.encodeTo(
        encodedValid, new MockBitInputStream("00000101"), 1, value -> value);
    final BitInputStream encodedInput = new MockBitInputStream(encodedValid.toString());
    final BitOutputStream decoded = new MockBitOutputStream();
    try {
      ByteArrayCodecAdapter.decodeFrom(encodedInput, decoded, 2, value -> value);
      fail("hint mismatch rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    try {
      ByteArrayCodecAdapter.decodeFrom(
          new MockBitInputStream("11111111111111111111111111111111"),
          new MockBitOutputStream(),
          null,
          value -> value);
      fail("out of range encoded length rejected");
    } catch (IllegalArgumentException expected) {
      // Good
    }
    final BitOutputStream badLength = new MockBitOutputStream();
    org.dcp.entities.primitives.UnsignedInteger value =
        new org.dcp.entities.primitives.UnsignedInteger(1, 32);
    value.writeTo(badLength);
    try {
      ByteArrayCodecAdapter.decodeFrom(
          new MockBitInputStream(badLength.toString()),
          new MockBitOutputStream(),
          null,
          bytes -> bytes);
      fail("truncated encoded bytes rejected");
    } catch (RuntimeException expected) {
      // Good
    }
    final BitInputStream validInput = new MockBitInputStream(encodedValid.toString());
    final BitOutputStream validOutput = new MockBitOutputStream();
    ByteArrayCodecAdapter.decodeFrom(validInput, validOutput, 1, input -> input);
    assertEquals("00000101", validOutput.toString());
    assertEquals(Collections.emptyList(), Collections.emptyList());
  }
}

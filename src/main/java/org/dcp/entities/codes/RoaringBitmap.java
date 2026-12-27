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

import static org.dcp.entities.Constants.BITS_IN_AN_INT;
import static org.dcp.entities.Constants.BITS_IN_A_SHORT;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Simple Roaring Bitmap over unsigned 32-bit integers.
 *
 * <p>Values are partitioned by their high 16 bits into containers. Low-cardinality containers use
 * sorted arrays and high-cardinality containers use 1024-word bitmaps. Includes a self-contained
 * binary serialization format.
 */
public class RoaringBitmap implements Iterable<Integer> {

  private static final int ARRAY_CONTAINER_THRESHOLD = 4096;

  private final TreeMap<Integer, Container> containers = new TreeMap<>();

  public RoaringBitmap() {}

  public void add(final int value) {
    final int highBits = value >>> 16;
    final int lowBits = value & 0xFFFF;
    final Container container = containers.get(highBits);
    if (container == null) {
      final ArrayContainer created = new ArrayContainer();
      created.add(lowBits);
      containers.put(highBits, created);
      return;
    }
    final Container updated = container.add(lowBits);
    if (updated != null) {
      containers.put(highBits, updated);
    }
  }

  public boolean remove(final int value) {
    final int highBits = value >>> 16;
    final int lowBits = value & 0xFFFF;
    final Container container = containers.get(highBits);
    if (container == null || !container.contains(lowBits)) return false;
    final Container updated = container.remove(lowBits);
    if (updated == null || updated.isEmpty()) {
      containers.remove(highBits);
    } else if (updated != container) {
      containers.put(highBits, updated);
    }
    return true;
  }

  public boolean contains(final int value) {
    final int highBits = value >>> 16;
    final int lowBits = value & 0xFFFF;
    final Container container = containers.get(highBits);
    return container != null && container.contains(lowBits);
  }

  public long cardinality() {
    long total = 0;
    for (final Container container : containers.values()) {
      total += container.cardinality();
    }
    return total;
  }

  public boolean isEmpty() {
    return containers.isEmpty();
  }

  public void clear() {
    containers.clear();
  }

  public int[] toArray() {
    final int[] result = new int[(int) cardinality()];
    int position = 0;
    for (final Map.Entry<Integer, Container> entry : containers.entrySet()) {
      final int highBits = entry.getKey();
      for (final int lowBits : entry.getValue().toArray()) {
        result[position++] = (highBits << 16) | lowBits;
      }
    }
    return result;
  }

  public void or(final RoaringBitmap other) {
    for (final int value : other.toArray()) {
      add(value);
    }
  }

  public void and(final RoaringBitmap other) {
    final List<Integer> keysToRemove = new ArrayList<>();
    for (final Map.Entry<Integer, Container> entry : containers.entrySet()) {
      final RoaringBitmap otherSingleKey = new RoaringBitmap();
      // Intersect container by checking values in this container against other.
      final Container container = entry.getValue();
      final ArrayContainer intersection = new ArrayContainer();
      final int highBits = entry.getKey();
      for (final int lowBits : container.toArray()) {
        final int value = (highBits << 16) | lowBits;
        if (other.contains(value)) {
          final Container updated = intersection.add(lowBits);
          if (updated != null) {
            // Intersection size cannot exceed either container; keep conversion simple.
          }
        }
      }
      if (intersection.isEmpty()) {
        keysToRemove.add(highBits);
      } else {
        entry.setValue(intersection.optimize());
      }
    }
    for (final int key : keysToRemove) {
      containers.remove(key);
    }
  }

  public void xor(final RoaringBitmap other) {
    for (final int value : other.toArray()) {
      if (contains(value)) {
        remove(value);
      } else {
        add(value);
      }
    }
  }

  public byte[] encode() {
    final ByteArrayBitOutputStream bitOutputStream = new ByteArrayBitOutputStream();
    new UnsignedInteger(containers.size(), BITS_IN_AN_INT).writeTo(bitOutputStream);
    for (final Map.Entry<Integer, Container> entry : containers.entrySet()) {
      final Container container = entry.getValue();
      new UnsignedInteger(entry.getKey(), BITS_IN_A_SHORT).writeTo(bitOutputStream);
      if (container instanceof BitmapContainer) {
        new org.dcp.entities.primitives.Boolean(true).writeTo(bitOutputStream);
        new UnsignedInteger(container.cardinality(), BITS_IN_AN_INT).writeTo(bitOutputStream);
        final long[] words = ((BitmapContainer) container).words;
        for (final long word : words) {
          new BigUnsignedInteger(unsignedBigInteger(word), 64).writeTo(bitOutputStream);
        }
      } else {
        new org.dcp.entities.primitives.Boolean(false).writeTo(bitOutputStream);
        final int[] values = container.toArray();
        new UnsignedInteger(values.length, BITS_IN_AN_INT).writeTo(bitOutputStream);
        for (final int value : values) {
          new UnsignedInteger(value, BITS_IN_A_SHORT).writeTo(bitOutputStream);
        }
      }
    }
    return bitOutputStream.toByteArray();
  }

  private static BigInteger unsignedBigInteger(final long word) {
    final BigInteger value = BigInteger.valueOf(word);
    return word < 0 ? value.add(BigInteger.ONE.shiftLeft(64)) : value;
  }

  public static RoaringBitmap decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 4) {
      throw new IllegalArgumentException("Encoded data is too short.");
    }
    final BitInputStream bitInputStream = new ByteArrayBitInputStream(encoded);
    try {
      final long containerCount =
          new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
      if (containerCount < 0 || containerCount > 65536) {
        throw new IllegalArgumentException(
            String.format("Container count out of range. Count: %d", containerCount));
      }
      final RoaringBitmap bitmap = new RoaringBitmap();
      for (int containerIter = 0; containerIter < containerCount; containerIter++) {
        final int key = (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
        final boolean isBitmap = bitInputStream.readBit().value();
        if (!isBitmap) {
          final long cardinality =
              new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
          if (cardinality < 0 || cardinality > ARRAY_CONTAINER_THRESHOLD) {
            throw new IllegalArgumentException(
                String.format("Array container cardinality out of range. %d", cardinality));
          }
          final ArrayContainer arrayContainer = new ArrayContainer();
          for (int index = 0; index < cardinality; index++) {
            final int value =
                (int) new UnsignedInteger(BITS_IN_A_SHORT).readFrom(bitInputStream).value();
            final Container updated = arrayContainer.add(value);
            if (updated instanceof BitmapContainer) {
              arrayContainer.replaceWith((BitmapContainer) updated);
            }
          }
          if (!arrayContainer.isEmpty()) {
            bitmap.containers.put(key, arrayContainer.optimize());
          }
        } else {
          final long cardinality =
              new UnsignedInteger(BITS_IN_AN_INT).readFrom(bitInputStream).value();
          if (cardinality < 0 || cardinality > 65536) {
            throw new IllegalArgumentException(
                String.format("Bitmap container cardinality out of range. %d", cardinality));
          }
          final BitmapContainer bitmapContainer = new BitmapContainer();
          for (int wordIter = 0; wordIter < 1024; wordIter++) {
            bitmapContainer.words[wordIter] =
                new BigUnsignedInteger(64).readFrom(bitInputStream).value().longValue();
          }
          bitmapContainer.cardinality = cardinality;
          if (cardinality > 0) {
            bitmap.containers.put(key, bitmapContainer);
          }
        }
      }
      return bitmap;
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException("Encoded Roaring bitmap truncated.", exception);
    }
  }

  @Override
  public Iterator<Integer> iterator() {
    final int[] values = toArray();
    final int[] position = {0};
    return new Iterator<Integer>() {
      @Override
      public boolean hasNext() {
        return position[0] < values.length;
      }

      @Override
      public Integer next() {
        return values[position[0]++];
      }
    };
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) return true;
    if (!(other instanceof RoaringBitmap)) return false;
    return Arrays.equals(toArray(), ((RoaringBitmap) other).toArray());
  }

  private interface Container {
    Container add(int lowBits);

    Container remove(int lowBits);

    boolean contains(int lowBits);

    long cardinality();

    boolean isEmpty();

    int[] toArray();
  }

  private static final class ArrayContainer implements Container {
    int[] values = new int[0];
    BitmapContainer promoted;

    @Override
    public Container add(final int lowBits) {
      if (promoted != null) {
        return promoted.add(lowBits);
      }
      final int position = Arrays.binarySearch(values, lowBits);
      if (position >= 0) return null;
      final int insertionPoint = -position - 1;
      final int[] newValues = new int[values.length + 1];
      System.arraycopy(values, 0, newValues, 0, insertionPoint);
      newValues[insertionPoint] = lowBits;
      System.arraycopy(
          values, insertionPoint, newValues, insertionPoint + 1, values.length - insertionPoint);
      values = newValues;
      if (values.length > ARRAY_CONTAINER_THRESHOLD) {
        final BitmapContainer bitmap = new BitmapContainer();
        for (final int value : values) bitmap.set(value);
        promoted = bitmap;
        return bitmap;
      }
      return null;
    }

    void replaceWith(final BitmapContainer bitmap) {
      promoted = bitmap;
    }

    Container optimize() {
      return promoted != null ? promoted : this;
    }

    @Override
    public Container remove(final int lowBits) {
      if (promoted != null) {
        return promoted.remove(lowBits);
      }
      final int position = Arrays.binarySearch(values, lowBits);
      if (position < 0) return this;
      final int[] newValues = new int[values.length - 1];
      System.arraycopy(values, 0, newValues, 0, position);
      System.arraycopy(values, position + 1, newValues, position, values.length - position - 1);
      values = newValues;
      return this;
    }

    @Override
    public boolean contains(final int lowBits) {
      return Arrays.binarySearch(values, lowBits) >= 0;
    }

    @Override
    public long cardinality() {
      return values.length;
    }

    @Override
    public boolean isEmpty() {
      return values.length == 0;
    }

    @Override
    public int[] toArray() {
      return Arrays.copyOf(values, values.length);
    }
  }

  private static final class BitmapContainer implements Container {
    final long[] words = new long[1024];
    long cardinality = 0;

    void set(final int lowBits) {
      final int wordIndex = lowBits >>> 6;
      final long mask = 1L << (lowBits & 63);
      if ((words[wordIndex] & mask) == 0) {
        words[wordIndex] |= mask;
        cardinality++;
      }
    }

    @Override
    public Container add(final int lowBits) {
      final int wordIndex = lowBits >>> 6;
      final long mask = 1L << (lowBits & 63);
      if ((words[wordIndex] & mask) != 0) return null;
      words[wordIndex] |= mask;
      cardinality++;
      return null;
    }

    @Override
    public Container remove(final int lowBits) {
      final int wordIndex = lowBits >>> 6;
      final long mask = 1L << (lowBits & 63);
      if ((words[wordIndex] & mask) == 0) return this;
      words[wordIndex] &= ~mask;
      cardinality--;
      if (cardinality <= ARRAY_CONTAINER_THRESHOLD) {
        final ArrayContainer array = new ArrayContainer();
        array.values = toArray();
        return array;
      }
      return this;
    }

    @Override
    public boolean contains(final int lowBits) {
      return (words[lowBits >>> 6] & (1L << (lowBits & 63))) != 0;
    }

    @Override
    public long cardinality() {
      return cardinality;
    }

    @Override
    public boolean isEmpty() {
      return cardinality == 0;
    }

    @Override
    public int[] toArray() {
      final int[] result = new int[(int) cardinality];
      int position = 0;
      for (int wordIter = 0; wordIter < 1024; wordIter++) {
        long word = words[wordIter];
        while (word != 0) {
          final int bit = Long.numberOfTrailingZeros(word);
          result[position++] = (wordIter << 6) + bit;
          word &= word - 1;
        }
      }
      return result;
    }
  }
}

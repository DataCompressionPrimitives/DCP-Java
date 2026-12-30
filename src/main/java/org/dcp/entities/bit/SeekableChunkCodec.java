/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.bit;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import org.dcp.entities.Constants;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;
import org.dcp.io.impl.ByteArrayBitInputStream;
import org.dcp.io.impl.ByteArrayBitOutputStream;

/**
 * Independent-chunk container wrapping any {@link BitStreamCodec}{@code <Long>}.
 *
 * <p>The container stores a fixed header, a {@code chunkCount + 1} offset table and independently
 * encoded chunks. Because chunks do not share codec state, callers can random-access a single chunk
 * with {@link #decodeChunk(byte[], int)} and encode or decode chunks in parallel with an {@link
 * ExecutorService}. Codec instances are never mutated; delegate codecs must be
 * stateless/thread-safe.
 *
 * <p><strong>Memory contract:</strong> {@link #encodeTo} and {@link #encode} buffer the complete
 * input and encoded container (up to {@code Integer.MAX_VALUE} bytes for array-backed operations);
 * {@link #decodeFrom} streams chunks with memory bounded by the chunk size plus one encoded chunk;
 * {@link #decode} buffers the full output and per-chunk results; {@link #decodeChunk} buffers one
 * chunk. Instances are immutable and thread-safe.
 */
public final class SeekableChunkCodec implements BitStreamCodec<SeekableChunkCodec.Hint> {

  private static final byte[] MAGIC = {(byte) 'D', (byte) 'C', (byte) 'K', (byte) '1'};
  private static final int VERSION = 1;
  private static final int MAGIC_BYTES = MAGIC.length;
  private static final int VERSION_BYTES = 1;
  private static final int HEADER_BYTES =
      MAGIC_BYTES
          + VERSION_BYTES
          + Constants.BYTES_IN_AN_INT
          + Constants.BYTES_IN_AN_INT
          + Constants.BYTES_IN_A_LONG;
  private static final int OFFSET_BYTES = Constants.BYTES_IN_A_LONG;

  private final BitStreamCodec<Long> delegate;

  public SeekableChunkCodec(final BitStreamCodec<Long> delegate) {
    if (delegate == null) {
      throw new IllegalArgumentException("Delegate codec must not be null.");
    }
    this.delegate = delegate;
  }

  /** Immutable container hint: total logical bytes and chunk size in bytes. */
  public static final class Hint {
    private final long totalLength;
    private final int chunkSize;

    public Hint(final long totalLength, final int chunkSize) {
      if (totalLength < 0) {
        throw new IllegalArgumentException(
            String.format("Total length must be non-negative: %d", totalLength));
      }
      if (chunkSize <= 0) {
        throw new IllegalArgumentException(
            String.format("Chunk size must be positive: %d", chunkSize));
      }
      this.totalLength = totalLength;
      this.chunkSize = chunkSize;
    }

    public long totalLength() {
      return totalLength;
    }

    public int chunkSize() {
      return chunkSize;
    }

    @Override
    public boolean equals(final Object other) {
      if (this == other) return true;
      if (!(other instanceof Hint)) return false;
      final Hint that = (Hint) other;
      return totalLength == that.totalLength && chunkSize == that.chunkSize;
    }

    @Override
    public int hashCode() {
      int result = Long.hashCode(totalLength);
      result = 31 * result + chunkSize;
      return result;
    }

    @Override
    public String toString() {
      return String.format(
          "SeekableChunkCodec.Hint{totalLength=%d, chunkSize=%d}", totalLength, chunkSize);
    }
  }

  @Override
  public void encodeTo(final BitOutputStream output, final BitInputStream input, final Hint hint) {
    if (output == null || input == null) {
      throw new IllegalArgumentException("Output and input streams must not be null.");
    }
    if (hint == null) {
      throw new IllegalArgumentException("Seekable chunk hint must not be null.");
    }
    if (hint.totalLength() > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format(
              "Seekable chunk encode length exceeds array limit: %d", hint.totalLength()));
    }
    final int length = (int) hint.totalLength();
    final byte[] data = new byte[length];
    input.readBytes(data, 0, length);
    final byte[] container = encode(data, hint.chunkSize(), null);
    output.writeBytes(container, 0, container.length);
  }

  @Override
  public void decodeFrom(
      final BitInputStream input, final BitOutputStream output, final Hint hint) {
    if (input == null || output == null) {
      throw new IllegalArgumentException("Input and output streams must not be null.");
    }
    final byte[] magic = new byte[MAGIC_BYTES];
    input.readBytes(magic, 0, magic.length);
    validateMagic(magic);
    final int version = input.readByte() & 0xFF;
    if (version != VERSION) {
      throw new IllegalArgumentException(
          "Unsupported seekable chunk container version: " + version);
    }
    final int chunkSize = readIntFromStream(input);
    final int chunkCount = readIntFromStream(input);
    final long totalLength = readLongFromStream(input);
    validateHeader(chunkSize, chunkCount, totalLength);
    final long expectedChunkCount = chunkCountFor(totalLength, chunkSize);
    if (chunkCount != expectedChunkCount) {
      throw new IllegalArgumentException("Seekable chunk count does not match container lengths.");
    }
    if (hint != null && (hint.totalLength() != totalLength || hint.chunkSize() != chunkSize)) {
      throw new IllegalArgumentException("Seekable chunk hint does not match container header.");
    }
    final long[] offsets = new long[chunkCount + 1];
    for (int index = 0; index <= chunkCount; index++) {
      offsets[index] = readLongFromStream(input);
    }
    validateOffsets(offsets);
    long decodedTotal = 0;
    for (int index = 0; index < chunkCount; index++) {
      final long encodedLengthLong = offsets[index + 1] - offsets[index];
      if (encodedLengthLong < 0 || encodedLengthLong > java.lang.Integer.MAX_VALUE) {
        throw new IllegalArgumentException("Seekable chunk encoded length out of range.");
      }
      final int encodedLength = (int) encodedLengthLong;
      final byte[] encoded = new byte[encodedLength];
      try {
        input.readBytes(encoded, 0, encodedLength);
      } catch (final IllegalStateException exception) {
        throw new IllegalArgumentException("Truncated seekable chunk container.", exception);
      }
      final int rawLength = rawChunkLength(totalLength, chunkSize, chunkCount, index);
      final byte[] decoded = decodeChunkBytes(encoded, 0, encodedLength, rawLength);
      output.writeBytes(decoded, 0, decoded.length);
      decodedTotal += decoded.length;
    }
    if (decodedTotal != totalLength) {
      throw new IllegalArgumentException(
          String.format(
              "Seekable chunk decoded length mismatch. Expected: %d Actual: %d",
              totalLength, decodedTotal));
    }
  }

  /** Encodes all chunks sequentially. */
  public byte[] encode(final byte[] data, final int chunkSize) {
    return encode(data, chunkSize, null);
  }

  /**
   * Encodes all chunks, optionally in parallel with the supplied executor.
   *
   * @param data logical input bytes
   * @param chunkSize positive chunk size
   * @param executor optional executor; null encodes sequentially
   * @return independent-chunk container bytes
   */
  public byte[] encode(final byte[] data, final int chunkSize, final ExecutorService executor) {
    if (data == null) {
      throw new IllegalArgumentException("Data must not be null.");
    }
    if (chunkSize <= 0) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be positive: %d", chunkSize));
    }
    final int chunkCount = chunkCountFor(data.length, chunkSize);
    final byte[][] encodedChunks = new byte[chunkCount][];
    if (executor == null) {
      for (int index = 0; index < chunkCount; index++) {
        encodedChunks[index] = encodeSingleChunk(data, index, chunkSize);
      }
    } else {
      final List<Future<byte[]>> futures = new ArrayList<>(chunkCount);
      for (int index = 0; index < chunkCount; index++) {
        final int chunkIndex = index;
        futures.add(
            executor.submit(
                (Callable<byte[]>) () -> encodeSingleChunk(data, chunkIndex, chunkSize)));
      }
      try {
        for (int index = 0; index < chunkCount; index++) {
          encodedChunks[index] = getFuture(futures.get(index));
        }
      } catch (final RuntimeException exception) {
        for (final Future<byte[]> future : futures) {
          future.cancel(true);
        }
        throw exception;
      }
    }
    return buildContainer(data.length, chunkSize, chunkCount, encodedChunks);
  }

  /** Decodes all chunks sequentially. */
  public byte[] decode(final byte[] container) {
    return decode(container, null);
  }

  /**
   * Decodes all chunks, optionally in parallel with the supplied executor.
   *
   * @param container independent-chunk container bytes
   * @param executor optional executor; null decodes sequentially
   * @return decoded logical bytes
   */
  public byte[] decode(final byte[] container, final ExecutorService executor) {
    final Layout layout = parse(container);
    if (layout.totalLength > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format(
              "Seekable chunk decode length exceeds array limit: %d", layout.totalLength));
    }
    final byte[] result = new byte[(int) layout.totalLength];
    if (layout.chunkCount == 0) return result;
    if (executor == null) {
      for (int index = 0; index < layout.chunkCount; index++) {
        final byte[] decoded = decodeChunk(container, layout, index);
        final int rawOffset = chunkRawOffset(layout.chunkSize, index);
        System.arraycopy(decoded, 0, result, rawOffset, decoded.length);
      }
    } else {
      final List<Future<byte[]>> futures = new ArrayList<>(layout.chunkCount);
      for (int index = 0; index < layout.chunkCount; index++) {
        final int chunkIndex = index;
        futures.add(
            executor.submit((Callable<byte[]>) () -> decodeChunk(container, layout, chunkIndex)));
      }
      try {
        for (int index = 0; index < layout.chunkCount; index++) {
          final byte[] decoded = getFuture(futures.get(index));
          final int rawOffset = chunkRawOffset(layout.chunkSize, index);
          System.arraycopy(decoded, 0, result, rawOffset, decoded.length);
        }
      } catch (final RuntimeException exception) {
        for (final Future<byte[]> future : futures) {
          future.cancel(true);
        }
        throw exception;
      }
    }
    return result;
  }

  /** Decodes one independently encoded chunk at {@code chunkIndex}. */
  public byte[] decodeChunk(final byte[] container, final int chunkIndex) {
    final Layout layout = parse(container);
    return decodeChunk(container, layout, chunkIndex);
  }

  public int chunkCount(final byte[] container) {
    return parse(container).chunkCount;
  }

  public int chunkSize(final byte[] container) {
    return parse(container).chunkSize;
  }

  public long totalLength(final byte[] container) {
    return parse(container).totalLength;
  }

  private byte[] encodeSingleChunk(final byte[] data, final int chunkIndex, final int chunkSize) {
    final int rawOffset = chunkRawOffset(chunkSize, chunkIndex);
    final int rawLength = Math.min(chunkSize, data.length - rawOffset);
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      delegate.encodeTo(
          output, new ByteArrayBitInputStream(data, rawOffset, rawLength), (long) rawLength);
      return output.toByteArray();
    }
  }

  private byte[] decodeChunk(final byte[] container, final Layout layout, final int chunkIndex) {
    if (chunkIndex < 0 || chunkIndex >= layout.chunkCount) {
      throw new IndexOutOfBoundsException(
          String.format(
              "Chunk index out of range. Index: %d Chunk count: %d",
              chunkIndex, layout.chunkCount));
    }
    final long encodedOffsetLong = layout.payloadStart + layout.offsets[chunkIndex];
    final long encodedLengthLong = layout.offsets[chunkIndex + 1] - layout.offsets[chunkIndex];
    if (encodedOffsetLong < 0
        || encodedOffsetLong > container.length
        || encodedLengthLong < 0
        || encodedLengthLong > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException("Seekable chunk offset table is invalid.");
    }
    final int encodedOffset = (int) encodedOffsetLong;
    final int encodedLength = (int) encodedLengthLong;
    final int rawLength =
        rawChunkLength(layout.totalLength, layout.chunkSize, layout.chunkCount, chunkIndex);
    return decodeChunkBytes(container, encodedOffset, encodedLength, rawLength);
  }

  private byte[] decodeChunkBytes(
      final byte[] encoded,
      final int encodedOffset,
      final int encodedLength,
      final int expectedRawLength) {
    try (ByteArrayBitOutputStream output = new ByteArrayBitOutputStream()) {
      try {
        delegate.decodeFrom(
            new ByteArrayBitInputStream(encoded, encodedOffset, encodedLength),
            output,
            (long) expectedRawLength);
      } catch (final IllegalStateException exception) {
        throw new IllegalArgumentException("Truncated seekable chunk payload.", exception);
      }
      final byte[] decoded = output.toByteArray();
      if (decoded.length != expectedRawLength) {
        throw new IllegalArgumentException(
            String.format(
                "Seekable chunk raw length mismatch. Expected: %d Actual: %d",
                expectedRawLength, decoded.length));
      }
      return decoded;
    }
  }

  private static byte[] buildContainer(
      final int totalLength,
      final int chunkSize,
      final int chunkCount,
      final byte[][] encodedChunks) {
    final long tableBytes = ((long) chunkCount + 1L) * OFFSET_BYTES;
    long totalBytes = HEADER_BYTES + tableBytes;
    for (final byte[] chunk : encodedChunks) {
      totalBytes = addExact(totalBytes, chunk.length, "Seekable chunk container too large.");
    }
    if (totalBytes > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Seekable chunk container exceeds array limit: %d", totalBytes));
    }
    final byte[] container = new byte[(int) totalBytes];
    int position = 0;
    System.arraycopy(MAGIC, 0, container, position, MAGIC_BYTES);
    position += MAGIC_BYTES;
    container[position++] = (byte) VERSION;
    writeInt(container, position, chunkSize);
    position += Constants.BYTES_IN_AN_INT;
    writeInt(container, position, chunkCount);
    position += Constants.BYTES_IN_AN_INT;
    writeLong(container, position, totalLength);
    position += Constants.BYTES_IN_A_LONG;
    long offset = 0;
    for (int index = 0; index <= chunkCount; index++) {
      writeLong(container, position, offset);
      position += OFFSET_BYTES;
      if (index < chunkCount) {
        offset += encodedChunks[index].length;
      }
    }
    for (final byte[] chunk : encodedChunks) {
      System.arraycopy(chunk, 0, container, position, chunk.length);
      position += chunk.length;
    }
    return container;
  }

  private static Layout parse(final byte[] container) {
    if (container == null) {
      throw new IllegalArgumentException("Container must not be null.");
    }
    if (container.length < HEADER_BYTES) {
      throw new IllegalArgumentException("Truncated seekable chunk container header.");
    }
    final byte[] magic = new byte[MAGIC_BYTES];
    System.arraycopy(container, 0, magic, 0, MAGIC_BYTES);
    validateMagic(magic);
    final int version = container[MAGIC_BYTES] & 0xFF;
    if (version != VERSION) {
      throw new IllegalArgumentException(
          "Unsupported seekable chunk container version: " + version);
    }
    int position = MAGIC_BYTES + VERSION_BYTES;
    final int chunkSize = readInt(container, position);
    position += Constants.BYTES_IN_AN_INT;
    final int chunkCount = readInt(container, position);
    position += Constants.BYTES_IN_AN_INT;
    final long totalLength = readLong(container, position);
    position += Constants.BYTES_IN_A_LONG;
    validateHeader(chunkSize, chunkCount, totalLength);
    final long expectedChunkCount = chunkCountFor(totalLength, chunkSize);
    if (chunkCount != expectedChunkCount) {
      throw new IllegalArgumentException("Seekable chunk count does not match container lengths.");
    }
    final long tableBytes = ((long) chunkCount + 1L) * OFFSET_BYTES;
    final long payloadStartLong = HEADER_BYTES + tableBytes;
    if (payloadStartLong > container.length) {
      throw new IllegalArgumentException("Truncated seekable chunk offset table.");
    }
    final long[] offsets = new long[chunkCount + 1];
    for (int index = 0; index <= chunkCount; index++) {
      offsets[index] = readLong(container, position);
      position += OFFSET_BYTES;
    }
    validateOffsets(offsets);
    final int payloadStart = (int) payloadStartLong;
    if (offsets[chunkCount] > container.length - payloadStart) {
      throw new IllegalArgumentException("Truncated seekable chunk payload.");
    }
    if (payloadStart + offsets[chunkCount] != container.length) {
      throw new IllegalArgumentException("Seekable chunk container has trailing bytes.");
    }
    return new Layout(chunkSize, chunkCount, totalLength, payloadStart, offsets);
  }

  private static void validateHeader(
      final int chunkSize, final int chunkCount, final long totalLength) {
    if (chunkSize <= 0) {
      throw new IllegalArgumentException(
          String.format("Chunk size must be positive: %d", chunkSize));
    }
    if (chunkCount < 0) {
      throw new IllegalArgumentException(
          String.format("Chunk count must be non-negative: %d", chunkCount));
    }
    if (totalLength < 0) {
      throw new IllegalArgumentException(
          String.format("Total length must be non-negative: %d", totalLength));
    }
  }

  private static void validateOffsets(final long[] offsets) {
    if (offsets.length == 0 || offsets[0] != 0) {
      throw new IllegalArgumentException("Seekable chunk offset table must start at zero.");
    }
    for (int index = 1; index < offsets.length; index++) {
      if (offsets[index] < offsets[index - 1]) {
        throw new IllegalArgumentException("Seekable chunk offsets must be non-decreasing.");
      }
      final long length = offsets[index] - offsets[index - 1];
      if (length > java.lang.Integer.MAX_VALUE) {
        throw new IllegalArgumentException("Seekable chunk encoded length out of range.");
      }
    }
  }

  private static void validateMagic(final byte[] magic) {
    for (int index = 0; index < MAGIC_BYTES; index++) {
      if (magic[index] != MAGIC[index]) {
        throw new IllegalArgumentException("Invalid seekable chunk container magic.");
      }
    }
  }

  private static int chunkCountFor(final long totalLength, final int chunkSize) {
    if (totalLength == 0) return 0;
    final long count = totalLength / chunkSize + (totalLength % chunkSize == 0 ? 0 : 1);
    if (count > java.lang.Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          String.format("Seekable chunk count exceeds array limit: %d", count));
    }
    return (int) count;
  }

  private static int rawChunkLength(
      final long totalLength, final int chunkSize, final int chunkCount, final int index) {
    if (index < chunkCount - 1) return chunkSize;
    return (int) (totalLength - (long) (chunkCount - 1) * chunkSize);
  }

  private static int chunkRawOffset(final int chunkSize, final int index) {
    return index * chunkSize;
  }

  private static byte[] getFuture(final Future<byte[]> future) {
    try {
      return future.get();
    } catch (final InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalArgumentException("Chunk processing interrupted.", exception);
    } catch (final ExecutionException exception) {
      final Throwable cause = exception.getCause();
      if (cause instanceof RuntimeException) {
        throw (RuntimeException) cause;
      }
      throw new IllegalArgumentException("Chunk processing failed.", cause);
    }
  }

  private static long addExact(final long left, final long right, final String message) {
    try {
      return Math.addExact(left, right);
    } catch (final ArithmeticException exception) {
      throw new IllegalArgumentException(message, exception);
    }
  }

  private static void writeInt(final byte[] destination, final int offset, final int value) {
    for (int index = 0; index < Constants.BYTES_IN_AN_INT; index++) {
      destination[offset + index] =
          (byte) (value >>> (Constants.BITS_IN_A_BYTE * (Constants.BYTES_IN_AN_INT - 1 - index)));
    }
  }

  private static int readInt(final byte[] source, final int offset) {
    int value = 0;
    for (int index = 0; index < Constants.BYTES_IN_AN_INT; index++) {
      value = (value << Constants.BITS_IN_A_BYTE) | (source[offset + index] & 0xFF);
    }
    return value;
  }

  private static void writeLong(final byte[] destination, final int offset, final long value) {
    for (int index = 0; index < Constants.BYTES_IN_A_LONG; index++) {
      destination[offset + index] =
          (byte) (value >>> (Constants.BITS_IN_A_BYTE * (Constants.BYTES_IN_A_LONG - 1 - index)));
    }
  }

  private static long readLong(final byte[] source, final int offset) {
    long value = 0L;
    for (int index = 0; index < Constants.BYTES_IN_A_LONG; index++) {
      value = (value << Constants.BITS_IN_A_BYTE) | (source[offset + index] & 0xFFL);
    }
    return value;
  }

  private static int readIntFromStream(final BitInputStream input) {
    int value = 0;
    for (int index = 0; index < Constants.BYTES_IN_AN_INT; index++) {
      value = (value << Constants.BITS_IN_A_BYTE) | (input.readByte() & 0xFF);
    }
    return value;
  }

  private static long readLongFromStream(final BitInputStream input) {
    long value = 0L;
    for (int index = 0; index < Constants.BYTES_IN_A_LONG; index++) {
      value = (value << Constants.BITS_IN_A_BYTE) | (input.readByte() & 0xFFL);
    }
    return value;
  }

  private static final class Layout {
    final int chunkSize;
    final int chunkCount;
    final long totalLength;
    final int payloadStart;
    final long[] offsets;

    Layout(
        final int chunkSize,
        final int chunkCount,
        final long totalLength,
        final int payloadStart,
        final long[] offsets) {
      this.chunkSize = chunkSize;
      this.chunkCount = chunkCount;
      this.totalLength = totalLength;
      this.payloadStart = payloadStart;
      this.offsets = offsets;
    }
  }
}

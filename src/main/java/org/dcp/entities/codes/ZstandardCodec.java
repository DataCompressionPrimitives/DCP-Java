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

import static org.dcp.entities.Constants.BITS_IN_A_BYTE;

import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Zstandard frame codec using the valid raw and RLE block subset.
 *
 * <p>Encodes and decodes standard frame headers and raw/RLE blocks directly over the supplied bit
 * streams without buffering the complete payload.
 */
public final class ZstandardCodec implements BitStreamCodec<Integer> {

  public ZstandardCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    if (hint == null || hint < 0) {
      throw new IllegalArgumentException("Zstandard length hint must be non-negative.");
    }
    bitOutputStream.writeByte(MAGIC0);
    bitOutputStream.writeByte(MAGIC1);
    bitOutputStream.writeByte(MAGIC2);
    bitOutputStream.writeByte(MAGIC3);
    bitOutputStream.writeByte(FRAME_HEADER_DESCRIPTOR);
    writeLittleEndian(bitOutputStream, hint, FRAME_HEADER_FCS_BYTES);
    if (hint == 0) {
      writeBlockHeader(bitOutputStream, true, BLOCK_TYPE_RAW, 0);
      return;
    }
    final byte[] chunk = new byte[ENCODE_BLOCK_SIZE];
    int remaining = hint;
    while (remaining > 0) {
      final int chunkSize = Math.min(ENCODE_BLOCK_SIZE, remaining);
      bitInputStream.readBytes(chunk, 0, chunkSize);
      final boolean lastBlock = chunkSize >= remaining;
      final byte firstByte = chunk[0];
      boolean uniform = true;
      for (int index = 1; index < chunkSize; index++) {
        if (chunk[index] != firstByte) {
          uniform = false;
          break;
        }
      }
      if (uniform) {
        writeBlockHeader(bitOutputStream, lastBlock, BLOCK_TYPE_RLE, chunkSize);
        bitOutputStream.writeByte(firstByte & 0xFF);
      } else {
        writeBlockHeader(bitOutputStream, lastBlock, BLOCK_TYPE_RAW, chunkSize);
        bitOutputStream.writeBytes(chunk, 0, chunkSize);
      }
      remaining -= chunkSize;
    }
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    if ((bitInputStream.readByte() & 0xFF) != MAGIC0
        || (bitInputStream.readByte() & 0xFF) != MAGIC1
        || (bitInputStream.readByte() & 0xFF) != MAGIC2
        || (bitInputStream.readByte() & 0xFF) != MAGIC3) {
      throw new IllegalArgumentException("Invalid Zstandard magic number.");
    }
    final int descriptor = bitInputStream.readByte() & 0xFF;
    if ((descriptor & 0x08) != 0) {
      throw new IllegalArgumentException("Reserved Zstandard frame header bit is set.");
    }
    final int fcsFlag = (descriptor >>> 6) & 3;
    final boolean singleSegment = ((descriptor >>> 5) & 1) != 0;
    if (((descriptor >>> 2) & 1) != 0) {
      throw new IllegalArgumentException("Zstandard content checksum is not supported.");
    }
    final int dictionaryFlag = descriptor & 3;
    if (!singleSegment) {
      bitInputStream.readByte();
    }
    final int dictionaryBytes;
    if (dictionaryFlag == 0) {
      dictionaryBytes = 0;
    } else if (dictionaryFlag == 1) {
      dictionaryBytes = 1;
    } else if (dictionaryFlag == 2) {
      dictionaryBytes = 2;
    } else {
      dictionaryBytes = 4;
    }
    for (int index = 0; index < dictionaryBytes; index++) {
      bitInputStream.readByte();
    }
    final int fcsBytes;
    if (fcsFlag == 0) {
      fcsBytes = singleSegment ? 1 : 0;
    } else if (fcsFlag == 1) {
      fcsBytes = 2;
    } else if (fcsFlag == 2) {
      fcsBytes = 4;
    } else {
      fcsBytes = 8;
    }
    long expectedLength = -1;
    if (fcsBytes > 0) {
      expectedLength = readLittleEndian(bitInputStream, fcsBytes);
      if (fcsBytes == 2) {
        expectedLength += FRAME_CONTENT_SIZE_TWO_BYTE_OFFSET;
      }
      if (expectedLength < 0 || expectedLength > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(
            String.format("Zstandard content size out of range: %d", expectedLength));
      }
    }
    final byte[] copyBuffer = new byte[8192];
    final byte[] rleBuffer = new byte[8192];
    long decodedBytes = 0;
    boolean lastBlock = false;
    while (!lastBlock) {
      final int blockHeader =
          (bitInputStream.readByte() & 0xFF)
              | ((bitInputStream.readByte() & 0xFF) << 8)
              | ((bitInputStream.readByte() & 0xFF) << 16);
      lastBlock = (blockHeader & 1) != 0;
      final int blockType = (blockHeader >>> BLOCK_LAST_FLAG_BITS) & BLOCK_TYPE_MASK;
      final int blockSize = (blockHeader >>> BLOCK_SIZE_SHIFT) & BLOCK_SIZE_MASK;
      if (blockSize > MAXIMUM_BLOCK_SIZE) {
        throw new IllegalArgumentException(
            String.format("Zstandard block size exceeds maximum: %d", blockSize));
      }
      if (blockType == BLOCK_TYPE_RAW) {
        int remaining = blockSize;
        while (remaining > 0) {
          final int chunkSize = Math.min(copyBuffer.length, remaining);
          bitInputStream.readBytes(copyBuffer, 0, chunkSize);
          bitOutputStream.writeBytes(copyBuffer, 0, chunkSize);
          remaining -= chunkSize;
          decodedBytes += chunkSize;
        }
      } else if (blockType == BLOCK_TYPE_RLE) {
        final byte value = (byte) bitInputStream.readByte();
        final int fillSize = Math.min(rleBuffer.length, blockSize);
        for (int index = 0; index < fillSize; index++) {
          rleBuffer[index] = value;
        }
        int remaining = blockSize;
        while (remaining > 0) {
          final int chunkSize = Math.min(fillSize, remaining);
          bitOutputStream.writeBytes(rleBuffer, 0, chunkSize);
          remaining -= chunkSize;
          decodedBytes += chunkSize;
        }
      } else if (blockType == 2) {
        throw new IllegalArgumentException(
            "Compressed Zstandard blocks are not supported by this codec subset.");
      } else {
        throw new IllegalArgumentException("Reserved Zstandard block type.");
      }
      if (decodedBytes > Integer.MAX_VALUE - 8) {
        throw new IllegalArgumentException("Zstandard output too large.");
      }
    }
    if (expectedLength >= 0 && decodedBytes != expectedLength) {
      throw new IllegalArgumentException(
          String.format(
              "Zstandard content size mismatch. Expected: %d Actual: %d",
              expectedLength, decodedBytes));
    }
    if (hint != null && hint != decodedBytes) {
      throw new IllegalArgumentException(
          String.format(
              "Zstandard length hint mismatch. Expected: %d Actual: %d", hint, decodedBytes));
    }
  }

  public static byte[] encode(final byte[] input) {
    return BitStreamCodecSupport.encodeRaw(new ZstandardCodec(), input);
  }

  public static byte[] decode(final byte[] encoded) {
    return BitStreamCodecSupport.decodeRaw(new ZstandardCodec(), encoded);
  }

  private static final int MAGIC0 = 0x28;
  private static final int MAGIC1 = 0xB5;
  private static final int MAGIC2 = 0x2F;
  private static final int MAGIC3 = 0xFD;

  // Zstandard frame header: 4-byte Frame_Content_Size and Single_Segment flag.
  private static final int FRAME_HEADER_FCS_FLAG = 2;
  private static final int FRAME_HEADER_SINGLE_SEGMENT = 1;
  private static final int FRAME_HEADER_FCS_BYTES = 4;
  private static final int FRAME_HEADER_DESCRIPTOR =
      (FRAME_HEADER_FCS_FLAG << 6) | (FRAME_HEADER_SINGLE_SEGMENT << 5);
  private static final int FRAME_CONTENT_SIZE_TWO_BYTE_OFFSET = 256;

  // Zstandard block header: 3 bytes = Last_Block(1) + Block_Type(2) + Block_Size(21).
  private static final int BLOCK_HEADER_BYTES = 3;
  private static final int BLOCK_LAST_FLAG_BITS = 1;
  private static final int BLOCK_TYPE_BITS = 2;
  private static final int BLOCK_TYPE_MASK = (1 << BLOCK_TYPE_BITS) - 1;
  private static final int BLOCK_SIZE_SHIFT = BLOCK_LAST_FLAG_BITS + BLOCK_TYPE_BITS;
  private static final int BLOCK_SIZE_BITS = BLOCK_HEADER_BYTES * BITS_IN_A_BYTE - BLOCK_SIZE_SHIFT;
  private static final int BLOCK_SIZE_MASK = (1 << BLOCK_SIZE_BITS) - 1;

  // The frame format limits a block to 128 KiB; encode half that so the chunking
  // size and the decoder validation share the same upper bound.
  private static final int MAXIMUM_BLOCK_SIZE = 128 * 1024;
  private static final int ENCODE_BLOCK_SIZE = MAXIMUM_BLOCK_SIZE / 2;
  private static final int BLOCK_TYPE_RAW = 0;
  private static final int BLOCK_TYPE_RLE = 1;

  private static void writeBlockHeader(
      final BitOutputStream output,
      final boolean lastBlock,
      final int blockType,
      final int blockSize) {
    final int header =
        (lastBlock ? 1 : 0) | (blockType << BLOCK_LAST_FLAG_BITS) | (blockSize << BLOCK_SIZE_SHIFT);
    output.writeByte(header & 0xFF);
    output.writeByte((header >>> 8) & 0xFF);
    output.writeByte((header >>> 16) & 0xFF);
  }

  private static void writeLittleEndian(
      final BitOutputStream output, final long value, final int byteCount) {
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      output.writeByte((int) ((value >>> (8 * byteIter)) & 0xFF));
    }
  }

  private static long readLittleEndian(final BitInputStream input, final int byteCount) {
    long value = 0;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (input.readByte() & 0xFF) << (8 * byteIter);
    }
    return value;
  }
}

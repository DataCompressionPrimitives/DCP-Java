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

import java.io.ByteArrayOutputStream;
import org.dcp.entities.bit.BitStreamCodec;
import org.dcp.entities.bit.ByteArrayCodecAdapter;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Zstandard frame codec using the valid raw and RLE block subset.
 *
 * <p>Produces standards-shaped Zstandard frames (magic, frame header with 4-byte content size and
 * single-segment flag, 3-byte block headers) and stores data in raw or RLE blocks. Compressed
 * blocks (block type 2) are rejected on decode.
 */
public final class ZstandardCodec implements BitStreamCodec<Integer> {

  public ZstandardCodec() {}

  @Override
  public void encodeTo(
      final BitOutputStream bitOutputStream,
      final BitInputStream bitInputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.encodeTo(bitOutputStream, bitInputStream, hint, ZstandardCodec::encode);
  }

  @Override
  public void decodeFrom(
      final BitInputStream bitInputStream,
      final BitOutputStream bitOutputStream,
      final Integer hint) {
    ByteArrayCodecAdapter.decodeFrom(bitInputStream, bitOutputStream, hint, ZstandardCodec::decode);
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

  public static byte[] encode(final byte[] input) {
    if (input == null) {
      throw new IllegalArgumentException("Input must not be null.");
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    output.write(MAGIC0);
    output.write(MAGIC1);
    output.write(MAGIC2);
    output.write(MAGIC3);
    output.write(FRAME_HEADER_DESCRIPTOR);
    writeLittleEndian(output, input.length, FRAME_HEADER_FCS_BYTES);
    if (input.length == 0) {
      writeBlockHeader(output, true, BLOCK_TYPE_RAW, 0);
      return output.toByteArray();
    }
    int position = 0;
    while (position < input.length) {
      final int chunkSize = Math.min(ENCODE_BLOCK_SIZE, input.length - position);
      final boolean lastBlock = position + chunkSize >= input.length;
      final byte firstByte = input[position];
      boolean uniform = true;
      for (int index = 1; index < chunkSize; index++) {
        if (input[position + index] != firstByte) {
          uniform = false;
          break;
        }
      }
      if (uniform) {
        writeBlockHeader(output, lastBlock, BLOCK_TYPE_RLE, chunkSize);
        output.write(firstByte & 0xFF);
      } else {
        writeBlockHeader(output, lastBlock, BLOCK_TYPE_RAW, chunkSize);
        output.write(input, position, chunkSize);
      }
      position += chunkSize;
    }
    return output.toByteArray();
  }

  public static byte[] decode(final byte[] encoded) {
    if (encoded == null) {
      throw new IllegalArgumentException("Encoded data must not be null.");
    }
    if (encoded.length < 9) {
      throw new IllegalArgumentException("Encoded Zstandard frame is too short.");
    }
    if ((encoded[0] & 0xFF) != MAGIC0
        || (encoded[1] & 0xFF) != MAGIC1
        || (encoded[2] & 0xFF) != MAGIC2
        || (encoded[3] & 0xFF) != MAGIC3) {
      throw new IllegalArgumentException("Invalid Zstandard magic number.");
    }
    final int[] position = {4};
    final int descriptor = encoded[position[0]++] & 0xFF;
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
      if (position[0] >= encoded.length) {
        throw new IllegalArgumentException("Zstandard window descriptor truncated.");
      }
      position[0]++;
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
    if (position[0] + dictionaryBytes > encoded.length) {
      throw new IllegalArgumentException("Zstandard dictionary id truncated.");
    }
    position[0] += dictionaryBytes;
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
      if (position[0] + fcsBytes > encoded.length) {
        throw new IllegalArgumentException("Zstandard frame content size truncated.");
      }
      expectedLength = readLittleEndian(encoded, position[0], fcsBytes);
      position[0] += fcsBytes;
      if (fcsBytes == 2) {
        expectedLength += FRAME_CONTENT_SIZE_TWO_BYTE_OFFSET;
      }
      if (expectedLength < 0 || expectedLength > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(
            String.format("Zstandard content size out of range: %d", expectedLength));
      }
    }
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    boolean lastBlock = false;
    while (!lastBlock) {
      if (position[0] + BLOCK_HEADER_BYTES > encoded.length) {
        throw new IllegalArgumentException("Zstandard block header truncated.");
      }
      final int blockHeader =
          (encoded[position[0]] & 0xFF)
              | ((encoded[position[0] + 1] & 0xFF) << 8)
              | ((encoded[position[0] + 2] & 0xFF) << 16);
      position[0] += BLOCK_HEADER_BYTES;
      lastBlock = (blockHeader & 1) != 0;
      final int blockType = (blockHeader >>> BLOCK_LAST_FLAG_BITS) & BLOCK_TYPE_MASK;
      final int blockSize = (blockHeader >>> BLOCK_SIZE_SHIFT) & BLOCK_SIZE_MASK;
      if (blockSize > MAXIMUM_BLOCK_SIZE) {
        throw new IllegalArgumentException(
            String.format("Zstandard block size exceeds maximum: %d", blockSize));
      }
      if (blockType == BLOCK_TYPE_RAW) {
        if (position[0] + blockSize > encoded.length) {
          throw new IllegalArgumentException("Zstandard raw block truncated.");
        }
        output.write(encoded, position[0], blockSize);
        position[0] += blockSize;
      } else if (blockType == BLOCK_TYPE_RLE) {
        if (position[0] >= encoded.length) {
          throw new IllegalArgumentException("Zstandard RLE block truncated.");
        }
        final byte value = encoded[position[0]++];
        for (int count = 0; count < blockSize; count++) {
          output.write(value);
        }
      } else if (blockType == 2) {
        throw new IllegalArgumentException(
            "Compressed Zstandard blocks are not supported by this codec subset.");
      } else {
        throw new IllegalArgumentException("Reserved Zstandard block type.");
      }
      if (output.size() > Integer.MAX_VALUE - 8) {
        throw new IllegalArgumentException("Zstandard output too large.");
      }
    }
    final byte[] result = output.toByteArray();
    if (expectedLength >= 0 && result.length != expectedLength) {
      throw new IllegalArgumentException(
          String.format(
              "Zstandard content size mismatch. Expected: %d Actual: %d",
              expectedLength, result.length));
    }
    return result;
  }

  private static void writeBlockHeader(
      final ByteArrayOutputStream output,
      final boolean lastBlock,
      final int blockType,
      final int blockSize) {
    final int header =
        (lastBlock ? 1 : 0) | (blockType << BLOCK_LAST_FLAG_BITS) | (blockSize << BLOCK_SIZE_SHIFT);
    output.write(header & 0xFF);
    output.write((header >>> 8) & 0xFF);
    output.write((header >>> 16) & 0xFF);
  }

  private static void writeLittleEndian(
      final ByteArrayOutputStream output, final long value, final int byteCount) {
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      output.write((int) ((value >>> (8 * byteIter)) & 0xFF));
    }
  }

  private static long readLittleEndian(final byte[] data, final int offset, final int byteCount) {
    long value = 0;
    for (int byteIter = 0; byteIter < byteCount; byteIter++) {
      value |= (long) (data[offset + byteIter] & 0xFF) << (8 * byteIter);
    }
    return value;
  }
}

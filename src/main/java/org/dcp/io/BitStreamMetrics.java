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
package org.dcp.io;

/** Live counters describing traffic through a bit stream implementation. */
public final class BitStreamMetrics {

  public static final BitStreamMetrics EMPTY = new BitStreamMetrics();

  private long bitsRead;
  private long bitsWritten;
  private long bytesRead;
  private long bytesWritten;
  private long flushes;

  public BitStreamMetrics() {}

  public long bitsRead() {
    return bitsRead;
  }

  public long bitsWritten() {
    return bitsWritten;
  }

  public long bytesRead() {
    return bytesRead;
  }

  public long bytesWritten() {
    return bytesWritten;
  }

  public long flushes() {
    return flushes;
  }

  public void recordBitRead() {
    bitsRead++;
  }

  public void recordBitsRead(final long count) {
    bitsRead += count;
  }

  public void recordByteRead() {
    bytesRead++;
    bitsRead += 8;
  }

  public void recordBytesRead(final long count) {
    bytesRead += count;
    bitsRead += count * 8;
  }

  public void recordBitWrite() {
    bitsWritten++;
  }

  public void recordBitsWritten(final long count) {
    bitsWritten += count;
  }

  public void recordByteWrite() {
    bytesWritten++;
    bitsWritten += 8;
  }

  public void recordBytesWritten(final long count) {
    bytesWritten += count;
    bitsWritten += count * 8;
  }

  public void recordFlush() {
    flushes++;
  }

  public void reset() {
    bitsRead = 0;
    bitsWritten = 0;
    bytesRead = 0;
    bytesWritten = 0;
    flushes = 0;
  }

  @Override
  public String toString() {
    return String.format(
        "bitsRead=%d bitsWritten=%d bytesRead=%d bytesWritten=%d flushes=%d",
        bitsRead, bitsWritten, bytesRead, bytesWritten, flushes);
  }
}

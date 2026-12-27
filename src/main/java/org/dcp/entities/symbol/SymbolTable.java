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
package org.dcp.entities.symbol;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.dcp.entities.bit.BitStreamSerializable;
import org.dcp.entities.primitives.BigUnsignedInteger;
import org.dcp.entities.primitives.UnsignedInteger;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/** Symbol table mapping strings to dense numeric codes with occurrence statistics and SerDe. */
public class SymbolTable implements BitStreamSerializable<SymbolTable> {

  private final Map<String, Integer> codeBySymbol = new HashMap<>();
  private final List<String> symbolByCode = new ArrayList<>();
  private final List<Long> occurrences = new ArrayList<>();

  public SymbolTable() {}

  public int add(final String symbol) {
    if (symbol == null) throw new IllegalArgumentException("Symbol must not be null.");
    Integer code = codeBySymbol.get(symbol);
    if (code == null) {
      code = symbolByCode.size();
      if (code > 0x7FFFFFFF) {
        throw new IllegalArgumentException("Symbol table capacity exceeded.");
      }
      codeBySymbol.put(symbol, code);
      symbolByCode.add(symbol);
      occurrences.add(0L);
    }
    occurrences.set(code, occurrences.get(code) + 1L);
    return code;
  }

  public Integer getCode(final String symbol) {
    return codeBySymbol.get(symbol);
  }

  public String getSymbol(final int code) {
    return symbolByCode.get(code);
  }

  public long getOccurrences(final int code) {
    return occurrences.get(code);
  }

  public int size() {
    return symbolByCode.size();
  }

  public List<String> symbols() {
    return Collections.unmodifiableList(symbolByCode);
  }

  @Override
  public SymbolTable readFrom(final BitInputStream bitInputStream) {
    final long count = new UnsignedInteger(32).readFrom(bitInputStream).value();
    if (count < 0 || count > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(String.format("Symbol count out of range: %d", count));
    }
    final SymbolTable table = new SymbolTable();
    for (int index = 0; index < count; index++) {
      final long byteLength = new UnsignedInteger(32).readFrom(bitInputStream).value();
      if (byteLength < 0 || byteLength > Integer.MAX_VALUE) {
        throw new IllegalArgumentException(
            String.format("Symbol byte length out of range: %d", byteLength));
      }
      final byte[] bytes = new byte[(int) byteLength];
      for (int byteIter = 0; byteIter < bytes.length; byteIter++) {
        bytes[byteIter] = (byte) new UnsignedInteger(8).readFrom(bitInputStream).value();
      }
      final long occurrenceCount =
          new BigUnsignedInteger(64).readFrom(bitInputStream).value().longValue();
      final String symbol = new String(bytes, StandardCharsets.UTF_8);
      final int code = table.add(symbol);
      table.occurrences.set(code, occurrenceCount);
    }
    return table;
  }

  @Override
  public void writeTo(final BitOutputStream bitOutputStream) {
    new UnsignedInteger(symbolByCode.size(), 32).writeTo(bitOutputStream);
    for (int code = 0; code < symbolByCode.size(); code++) {
      final byte[] bytes = symbolByCode.get(code).getBytes(StandardCharsets.UTF_8);
      new UnsignedInteger(bytes.length, 32).writeTo(bitOutputStream);
      for (final byte value : bytes) {
        new UnsignedInteger(value & 0xFF, 8).writeTo(bitOutputStream);
      }
      new BigUnsignedInteger(java.math.BigInteger.valueOf(occurrences.get(code)), 64)
          .writeTo(bitOutputStream);
    }
  }
}

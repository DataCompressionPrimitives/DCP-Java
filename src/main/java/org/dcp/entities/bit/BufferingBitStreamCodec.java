/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.bit;

/**
 * Marker interface for codecs whose encoding path buffers the hinted input in memory for a two-pass
 * analysis or match-finding stage.
 *
 * <p>Implementations keep the standard {@link BitStreamCodec} contract and add no methods. Callers
 * can use {@code codec instanceof BufferingBitStreamCodec} to budget memory before encoding large
 * streams.
 */
public interface BufferingBitStreamCodec<H> extends BitStreamCodec<H> {}

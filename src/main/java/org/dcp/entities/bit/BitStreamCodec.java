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
package org.dcp.entities.bit;

import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Streaming codec that transforms values between a bit input stream and a bit output stream.
 *
 * <p>The hint parameter carries the framing information a streaming codec needs instead of
 * embedding lengths in its output. Byte codecs use an {@link Integer} length hint; codecs that need
 * additional parameters can define a dedicated hint type.
 */
public interface BitStreamCodec<H> {

  void encodeTo(BitOutputStream bitOutputStream, BitInputStream bitInputStream, H hint);

  void decodeFrom(BitInputStream bitInputStream, BitOutputStream bitOutputStream, H hint);
}

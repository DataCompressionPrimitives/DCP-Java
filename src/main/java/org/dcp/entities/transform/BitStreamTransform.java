/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.transform;

import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Invertible bit-stream pre-/post-filter stage.
 *
 * <p>{@link #forward} transforms input into output; {@link #inverse} restores the original stream.
 * Implementations must be independent of container formats and should be stateless so instances can
 * be shared safely. The hint carries any stage-specific framing information (for example a byte
 * count or cutoff); a null hint is allowed only when the transform is self-terminating.
 *
 * @param <H> immutable hint type
 */
public interface BitStreamTransform<H> {

  /**
   * Transforms input into output.
   *
   * @param out destination stream
   * @param in source stream
   * @param hint immutable stage hint, possibly null when self-terminating
   */
  void forward(BitOutputStream out, BitInputStream in, H hint);

  /**
   * Inverse of {@link #forward}.
   *
   * @param out destination stream
   * @param in transformed source stream
   * @param hint immutable stage hint, possibly null when self-terminating
   */
  void inverse(BitOutputStream out, BitInputStream in, H hint);
}

/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.specialized;

/**
 * Reversible scanline predictors used by PNG-like delta filters: None, Sub, Up, Average and Paeth.
 */
public final class PredictiveFilter {

  public static final int NONE = 0;
  public static final int SUB = 1;
  public static final int UP = 2;
  public static final int AVERAGE = 3;
  public static final int PAETH = 4;

  private PredictiveFilter() {}

  public static int predict(final int filter, final int left, final int up, final int upLeft) {
    switch (filter) {
      case NONE:
        return 0;
      case SUB:
        return left;
      case UP:
        return up;
      case AVERAGE:
        return (left + up) >>> 1;
      case PAETH:
        return paeth(left, up, upLeft);
      default:
        throw new IllegalArgumentException(String.format("Unknown predictive filter: %d", filter));
    }
  }

  public static int encode(
      final int filter, final int value, final int left, final int up, final int upLeft) {
    return (value - predict(filter, left, up, upLeft)) & 0xFF;
  }

  public static int decode(
      final int filter, final int value, final int left, final int up, final int upLeft) {
    return (value + predict(filter, left, up, upLeft)) & 0xFF;
  }

  public static int paeth(final int left, final int up, final int upLeft) {
    final int estimate = left + up - upLeft;
    final int leftDistance = Math.abs(estimate - left);
    final int upDistance = Math.abs(estimate - up);
    final int upLeftDistance = Math.abs(estimate - upLeft);
    if (leftDistance <= upDistance && leftDistance <= upLeftDistance) return left;
    if (upDistance <= upLeftDistance) return up;
    return upLeft;
  }
}

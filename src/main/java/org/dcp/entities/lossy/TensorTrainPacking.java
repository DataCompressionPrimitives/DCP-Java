/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.entities.lossy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.dcp.entities.bit.BitStreamCodecSupport;
import org.dcp.io.BitInputStream;
import org.dcp.io.BitOutputStream;

/**
 * Matrix-product-state (tensor-train) core packing and contraction.
 *
 * <p>A core has shape {@code [leftRank, physicalSize, rightRank]}. {@link #pack} serializes the
 * cores with 32-bit counts and double values; {@link #unpack} restores them; {@link #contract}
 * contracts a chain of cores into its dense vector. All operations are stateless and validate
 * adjacent rank compatibility.
 */
public final class TensorTrainPacking {

  /** Immutable rank-3 MPS core in row-major order {@code [left, physical, right]}. */
  public static final class Core {
    private final int leftRank;
    private final int physicalSize;
    private final int rightRank;
    private final double[] values;

    public Core(
        final int leftRank, final int physicalSize, final int rightRank, final double[] values) {
      if (leftRank <= 0 || physicalSize <= 0 || rightRank <= 0) {
        throw new IllegalArgumentException("Core dimensions must be positive.");
      }
      if (values == null || values.length != leftRank * physicalSize * rightRank) {
        throw new IllegalArgumentException("Core value count does not match dimensions.");
      }
      this.leftRank = leftRank;
      this.physicalSize = physicalSize;
      this.rightRank = rightRank;
      this.values = values.clone();
    }

    public int leftRank() {
      return leftRank;
    }

    public int physicalSize() {
      return physicalSize;
    }

    public int rightRank() {
      return rightRank;
    }

    public double[] values() {
      return values.clone();
    }

    public double value(final int left, final int physical, final int right) {
      if (left < 0
          || left >= leftRank
          || physical < 0
          || physical >= physicalSize
          || right < 0
          || right >= rightRank) {
        throw new IndexOutOfBoundsException("Core index out of bounds.");
      }
      return values[(left * physicalSize + physical) * rightRank + right];
    }

    double rawValue(final int left, final int physical, final int right) {
      return values[(left * physicalSize + physical) * rightRank + right];
    }
  }

  private TensorTrainPacking() {}

  public static void pack(final BitOutputStream output, final List<Core> cores) {
    if (output == null) throw new IllegalArgumentException("Output must not be null.");
    if (cores == null) throw new IllegalArgumentException("Cores must not be null.");
    BitStreamCodecSupport.writeInt(output, cores.size());
    for (final Core core : cores) {
      if (core == null) throw new IllegalArgumentException("Core must not be null.");
      BitStreamCodecSupport.writeInt(output, core.leftRank);
      BitStreamCodecSupport.writeInt(output, core.physicalSize);
      BitStreamCodecSupport.writeInt(output, core.rightRank);
      for (final double value : core.values) {
        BitStreamCodecSupport.writeDouble(output, value);
      }
    }
  }

  public static List<Core> unpack(final BitInputStream input) {
    if (input == null) throw new IllegalArgumentException("Input must not be null.");
    final int coreCount = BitStreamCodecSupport.readInt(input);
    if (coreCount < 0) {
      throw new IllegalArgumentException("Negative tensor-train core count.");
    }
    final List<Core> cores = new ArrayList<>(coreCount);
    for (int coreIndex = 0; coreIndex < coreCount; coreIndex++) {
      final int leftRank = BitStreamCodecSupport.readInt(input);
      final int physicalSize = BitStreamCodecSupport.readInt(input);
      final int rightRank = BitStreamCodecSupport.readInt(input);
      if (leftRank <= 0 || physicalSize <= 0 || rightRank <= 0) {
        throw new IllegalArgumentException("Invalid tensor-train core dimensions.");
      }
      final long valueCount = (long) leftRank * physicalSize * rightRank;
      if (valueCount > java.lang.Integer.MAX_VALUE) {
        throw new IllegalArgumentException("Tensor-train core is too large.");
      }
      final double[] values = new double[(int) valueCount];
      for (int index = 0; index < values.length; index++) {
        values[index] = BitStreamCodecSupport.readDouble(input);
      }
      cores.add(new Core(leftRank, physicalSize, rightRank, values));
    }
    return cores;
  }

  public static double[] contract(final List<Core> cores) {
    if (cores == null) throw new IllegalArgumentException("Cores must not be null.");
    if (cores.isEmpty()) return new double[0];
    validateCores(cores);
    return contractGeneral(cores);
  }

  /**
   * Evaluates one tensor element by contracting the cores with fixed physical coordinates instead
   * of materializing the full dense tensor. Each coordinate must index the matching core's physical
   * dimension.
   */
  public static double contractAt(final List<Core> cores, final int... coordinates) {
    if (cores == null) throw new IllegalArgumentException("Cores must not be null.");
    if (coordinates == null) throw new IllegalArgumentException("Coordinates must not be null.");
    if (cores.isEmpty() || coordinates.length != cores.size()) {
      throw new IllegalArgumentException("One coordinate per core is required.");
    }
    validateCores(cores);
    double[] state = {1.0};
    int currentRank = 1;
    for (int coreIndex = 0; coreIndex < cores.size(); coreIndex++) {
      final Core core = cores.get(coreIndex);
      final int physical = coordinates[coreIndex];
      if (physical < 0 || physical >= core.physicalSize) {
        throw new IndexOutOfBoundsException(
            "Tensor-train coordinate out of range at core " + coreIndex + ": " + physical);
      }
      final double[] next = new double[core.rightRank];
      for (int left = 0; left < currentRank; left++) {
        final double stateValue = state[left];
        if (stateValue == 0.0) continue;
        for (int right = 0; right < core.rightRank; right++) {
          next[right] += stateValue * core.rawValue(left, physical, right);
        }
      }
      state = next;
      currentRank = core.rightRank;
    }
    return state[0];
  }

  private static void validateCores(final List<Core> cores) {
    for (int index = 0; index < cores.size(); index++) {
      final Core core = cores.get(index);
      if (core == null) throw new IllegalArgumentException("Core must not be null.");
      if (index == 0 && core.leftRank != 1) {
        throw new IllegalArgumentException("First MPS core left rank must be 1.");
      }
      if (index > 0 && core.leftRank != cores.get(index - 1).rightRank) {
        throw new IllegalArgumentException("Adjacent MPS core ranks do not match.");
      }
    }
    if (cores.get(cores.size() - 1).rightRank != 1) {
      throw new IllegalArgumentException("Last MPS core right rank must be 1.");
    }
  }

  /**
   * Contracts cores with a dense state vector carried through the chain. Two state buffers sized to
   * the largest intermediate tensor are allocated once and reused; the final state is trimmed to
   * the contracted size.
   */
  private static double[] contractGeneral(final List<Core> cores) {
    int maximumStateSize = 1;
    int accumulatedDimensions = 1;
    for (final Core core : cores) {
      final long nextDimensions = (long) accumulatedDimensions * core.physicalSize;
      final long nextStateSize = nextDimensions * core.rightRank;
      if (nextDimensions > Integer.MAX_VALUE || nextStateSize > Integer.MAX_VALUE) {
        throw new IllegalArgumentException("Tensor-train contraction state is too large.");
      }
      accumulatedDimensions = (int) nextDimensions;
      maximumStateSize = Math.max(maximumStateSize, (int) nextStateSize);
    }
    double[] state = new double[maximumStateSize];
    double[] next = new double[maximumStateSize];
    state[0] = 1.0;
    accumulatedDimensions = 1;
    int currentRank = 1;
    int currentStateSize = 1;
    for (final Core core : cores) {
      final int physical = core.physicalSize;
      final int nextStateSize = accumulatedDimensions * physical * core.rightRank;
      Arrays.fill(next, 0, nextStateSize, 0.0);
      for (int prefix = 0; prefix < accumulatedDimensions; prefix++) {
        for (int physicalValue = 0; physicalValue < physical; physicalValue++) {
          for (int left = 0; left < currentRank; left++) {
            final double stateValue = state[prefix * currentRank + left];
            if (stateValue == 0.0) continue;
            final int base = (prefix * physical + physicalValue) * core.rightRank;
            for (int right = 0; right < core.rightRank; right++) {
              next[base + right] += stateValue * core.rawValue(left, physicalValue, right);
            }
          }
        }
      }
      accumulatedDimensions *= physical;
      currentRank = core.rightRank;
      currentStateSize = nextStateSize;
      final double[] swap = state;
      state = next;
      next = swap;
    }
    return Arrays.copyOf(state, currentStateSize);
  }
}

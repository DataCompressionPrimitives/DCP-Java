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
 * Symplectic Euler particle trajectory integrator with energy and momentum diagnostics.
 *
 * <p>Acceleration is supplied by a stateless callback evaluated at the current positions. The
 * integrator updates velocities first and positions second (symplectic Euler), which keeps
 * Hamiltonian energy drift bounded for oscillatory systems and conserves momentum for free
 * particles. All arrays are caller-owned and copied into immutable diagnostics results.
 */
public final class SymplecticIntegrator {

  /** Position-dependent acceleration provider. */
  public interface Acceleration {
    double accelerate(int step, int dimension, double[] positions);
  }

  /** Immutable trajectory result. */
  public static final class Result {
    private final double[] positions;
    private final double[] velocities;
    private final double initialEnergy;
    private final double finalEnergy;
    private final double initialMomentum;
    private final double finalMomentum;

    private Result(
        final double[] positions,
        final double[] velocities,
        final double initialEnergy,
        final double finalEnergy,
        final double initialMomentum,
        final double finalMomentum) {
      this.positions = positions.clone();
      this.velocities = velocities.clone();
      this.initialEnergy = initialEnergy;
      this.finalEnergy = finalEnergy;
      this.initialMomentum = initialMomentum;
      this.finalMomentum = finalMomentum;
    }

    public double[] positions() {
      return positions.clone();
    }

    public double[] velocities() {
      return velocities.clone();
    }

    public double initialEnergy() {
      return initialEnergy;
    }

    public double finalEnergy() {
      return finalEnergy;
    }

    public double initialMomentum() {
      return initialMomentum;
    }

    public double finalMomentum() {
      return finalMomentum;
    }
  }

  private SymplecticIntegrator() {}

  public static Result simulate(
      final double[] initialPositions,
      final double[] initialVelocities,
      final int steps,
      final double timeStep,
      final Acceleration acceleration) {
    if (initialPositions == null || initialVelocities == null) {
      throw new IllegalArgumentException("Initial positions and velocities must not be null.");
    }
    if (initialPositions.length != initialVelocities.length) {
      throw new IllegalArgumentException("Positions and velocities must have equal lengths.");
    }
    if (steps < 0) throw new IllegalArgumentException("Steps must be non-negative.");
    if (!(timeStep > 0.0) || Double.isInfinite(timeStep)) {
      throw new IllegalArgumentException("Time step must be positive and finite.");
    }
    if (acceleration == null) {
      throw new IllegalArgumentException("Acceleration must not be null.");
    }
    final int dimensions = initialPositions.length;
    final double[] positions = initialPositions.clone();
    final double[] velocities = initialVelocities.clone();
    final double initialEnergy =
        kineticEnergy(velocities) + potentialEnergy(positions, acceleration, 0);
    final double initialMomentum = momentum(velocities);
    for (int step = 0; step < steps; step++) {
      for (int dimension = 0; dimension < dimensions; dimension++) {
        velocities[dimension] += acceleration.accelerate(step, dimension, positions) * timeStep;
      }
      for (int dimension = 0; dimension < dimensions; dimension++) {
        positions[dimension] += velocities[dimension] * timeStep;
      }
    }
    final double finalEnergy =
        kineticEnergy(velocities) + potentialEnergy(positions, acceleration, steps);
    final double finalMomentum = momentum(velocities);
    return new Result(
        positions, velocities, initialEnergy, finalEnergy, initialMomentum, finalMomentum);
  }

  private static double kineticEnergy(final double[] velocities) {
    double energy = 0.0;
    for (final double velocity : velocities) energy += 0.5 * velocity * velocity;
    return energy;
  }

  private static double potentialEnergy(
      final double[] positions, final Acceleration acceleration, final int step) {
    double energy = 0.0;
    for (int dimension = 0; dimension < positions.length; dimension++) {
      energy += -0.5 * positions[dimension] * acceleration.accelerate(step, dimension, positions);
    }
    return energy;
  }

  private static double momentum(final double[] velocities) {
    double momentum = 0.0;
    for (final double velocity : velocities) momentum += velocity;
    return momentum;
  }
}

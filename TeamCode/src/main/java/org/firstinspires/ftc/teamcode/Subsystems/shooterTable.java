package org.firstinspires.ftc.teamcode.Subsystems;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.Subsystems.TurretConstants.Alliance;
import org.firstinspires.ftc.teamcode.utils.LookupTable;

/**
 * Distance -> shooter setpoint lookup.
 *
 * Distance is measured in Pedro field units (inches) from the TURRET
 * to the currently selected goal, the same distance Turret already uses.
 *
 * Inputs outside the table range clamp to the first/last entry
 * (that is how LookupTable behaves), so the extremes of the table
 * are your safe fallback values.
 */
public class shooterTable {

    // =====================================
    // TUNING DATA  (PLACEHOLDERS - replace with measured values)
    // =====================================

    // Distance to goal, inches. Must be strictly increasing, no duplicates.
    private static final double[] DISTANCE_IN = {
            30,
            45,
            60,
            75,
            90,
            105,
            120
    };

    // Flywheel target at each distance (ticks/sec or RPM, whatever your
    // shooter code uses). PLACEHOLDER values.
    private static final double[] FLYWHEEL_VELOCITY = {
            1000,
            1100,
            1200,
            1300,
            1400,
            1500,
            1600
    };

    // Shots are only allowed between these distances (inches).
    // Defaults to the ends of the table; raise MIN if the shooter can't
    // make close shots, or lower MAX if long shots are unreliable.
    public static final double MIN_SHOOT_DISTANCE_IN = DISTANCE_IN[0];
    public static final double MAX_SHOOT_DISTANCE_IN = DISTANCE_IN[DISTANCE_IN.length - 1];

    private static final LookupTable VELOCITY_TABLE =
            LookupTable.fromArrays(DISTANCE_IN, FLYWHEEL_VELOCITY);

    // =====================================
    // OUTPUT
    // =====================================

    public static final class Setpoint {
        public final double distanceIn;
        public final double flywheelVelocity;
        public final boolean inRange; // within MIN/MAX shoot distance

        public Setpoint(double distanceIn, double flywheelVelocity, boolean inRange) {
            this.distanceIn = distanceIn;
            this.flywheelVelocity = flywheelVelocity;
            this.inRange = inRange;
        }
    }

    // =====================================
    // LOOKUP
    // =====================================

    /** Setpoint for a raw distance (inches). */
    public static Setpoint forDistance(double distanceIn) {
        return new Setpoint(
                distanceIn,
                VELOCITY_TABLE.interpolate(distanceIn),
                inShootingRange(distanceIn)
        );
    }

    /**
     * Setpoint for the goal the turret is currently tracking.
     * Uses turret.pickGoal(), which keeps the hysteresis state, so the
     * shooter and turret always agree on which goal is active.
     *
     * Call this once per loop, not several times.
     */
    public static Setpoint forCurrentGoal(Turret turret, Pose robot, Alliance alliance) {
        Pose goal = turret.pickGoal(robot, alliance);
        double distance = Turret.distanceToTarget(robot, goal);
        return forDistance(distance);
    }

    /** True if the distance is between MIN_SHOOT_DISTANCE_IN and MAX_SHOOT_DISTANCE_IN. */
    public static boolean inShootingRange(double distanceIn) {
        return distanceIn >= MIN_SHOOT_DISTANCE_IN
                && distanceIn <= MAX_SHOOT_DISTANCE_IN;
    }
}
package org.firstinspires.ftc.teamcode.Subsystems;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.Subsystems.TurretConstants.Alliance;
import org.firstinspires.ftc.teamcode.utils.LookupTable;

/**
 * Distance -> shooter setpoint lookup.
 *
 * Distance is measured in inches from the TURRET AXIS to the center of the
 * currently selected cell. It comes from the Limelight when the camera has a
 * good reading, and from the robot pose otherwise.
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
            33,
            40,
            46,
            49
    };

    // Flywheel target at each distance (ticks/sec or RPM, whatever your
    // shooter code uses). PLACEHOLDER values.
    private static final double[] FLYWHEEL_VELOCITY = {
            1340,
            1380,
            1520,
            1560

    };

    // Shots are only allowed between these distances (inches).
    // Defaults to the ends of the table; raise MIN if the shooter can't
    // make close shots, or lower MAX if long shots are unreliable.
    public static final double MIN_SHOOT_DISTANCE_IN = DISTANCE_IN[0];
    public static final double MAX_SHOOT_DISTANCE_IN = DISTANCE_IN[DISTANCE_IN.length - 1];

    private static final LookupTable VELOCITY_TABLE =
            LookupTable.fromArrays(DISTANCE_IN, FLYWHEEL_VELOCITY);

    // Ignore the camera if it disagrees with the pose distance by more than this (inches).
    // Catches a wrong or tipped tag. Pose drift of a few inches is fine.
    public static final double MAX_CAMERA_POSE_DISAGREE_IN = 24;

    // =====================================
    // OUTPUT
    // =====================================

    public static final class Setpoint {
        public final double distanceIn;       // the distance the table was actually read at
        public final double flywheelVelocity;
        public final boolean inRange;         // within MIN/MAX shoot distance
        public final double poseDistanceIn;   // distance from the robot pose
        public final double cameraDistanceIn; // distance from the Limelight (NaN = no good reading)
        public final boolean usedCamera;      // true if distanceIn came from the camera

        public Setpoint(double distanceIn, double flywheelVelocity, boolean inRange) {
            this(distanceIn, flywheelVelocity, inRange, distanceIn, Double.NaN, false);
        }

        public Setpoint(
                double distanceIn,
                double flywheelVelocity,
                boolean inRange,
                double poseDistanceIn,
                double cameraDistanceIn,
                boolean usedCamera
        ) {
            this.distanceIn = distanceIn;
            this.flywheelVelocity = flywheelVelocity;
            this.inRange = inRange;
            this.poseDistanceIn = poseDistanceIn;
            this.cameraDistanceIn = cameraDistanceIn;
            this.usedCamera = usedCamera;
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

    /**
     * Same as above, but prefers the Limelight's distance to the cell when it has a good
     * reading, and falls back to the pose distance when it doesn't (no tags in view, or the
     * camera disagrees with the pose by more than MAX_CAMERA_POSE_DISAGREE_IN).
     *
     * Call this once per loop, not several times.
     */
    public static Setpoint forCurrentGoal(
            Turret turret,
            Limelight limelight,
            Pose robot,
            Alliance alliance
    ) {
        Pose goal = turret.pickGoal(robot, alliance);
        double poseDistance = Turret.distanceToTarget(robot, goal);

        // Goal 0 is the lower (audience-side) cell, goal 1 the upper (opposite-side) cell.
        boolean red = alliance == Alliance.RED;
        boolean audience = turret.getCurrentGoal() == 0;

        double cameraDistance = limelight.cellDistanceIn(
                Limelight.cellTagMin(red, audience),
                Limelight.cellTagMax(red, audience)
        );

        boolean useCamera = !Double.isNaN(cameraDistance)
                && Math.abs(cameraDistance - poseDistance) <= MAX_CAMERA_POSE_DISAGREE_IN;

        double distance = useCamera ? cameraDistance : poseDistance;

        return new Setpoint(
                distance,
                VELOCITY_TABLE.interpolate(distance),
                inShootingRange(distance),
                poseDistance,
                cameraDistance,
                useCamera
        );
    }

    /** True if the distance is between MIN_SHOOT_DISTANCE_IN and MAX_SHOOT_DISTANCE_IN. */
    public static boolean inShootingRange(double distanceIn) {
        return distanceIn >= MIN_SHOOT_DISTANCE_IN
                && distanceIn <= MAX_SHOOT_DISTANCE_IN;
    }
}
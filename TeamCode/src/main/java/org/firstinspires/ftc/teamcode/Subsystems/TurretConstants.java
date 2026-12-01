package org.firstinspires.ftc.teamcode.Subsystems;

import com.pedropathing.math.Pose;

public class TurretConstants {

    public enum Alliance {
        RED,
        BLUE
    }

    // =====================================
    // HARDWARE NAMES
    // =====================================

    public static final String SERVO_A = "TurretA";
    public static final String SERVO_B = "TurretB";

    // Flip a servo's position (1 - pos) if it moves the wrong way.
    // Both servos should push the turret the same direction.
    public static final boolean SERVO_A_REVERSED = false;
    public static final boolean SERVO_B_REVERSED = false;

    // Set true if increasing turret angle (CCW) needs LOWER servo position.
    public static final boolean TURRET_REVERSED = false;

    // =====================================
    // SERVO RANGE
    // =====================================

    // REV Smart Robot Servo in servo mode: 500-2500 us = 270 degrees.
    public static final int SERVO_PWM_MIN_US = 500;
    public static final int SERVO_PWM_MAX_US = 2500;

    // Total turret rotation for the full 0..1 servo range.
    // (270 deg servo * 4 / 2.75 = ~392.7 deg)
    public static final double TURRET_TRAVEL_RAD =
            Math.toRadians(393);

    // Turret angle when the servos are at position 0.5.
    // Adjust if the turret doesn't face forward at center.
    public static final double ZERO_OFFSET_RAD = 0;

    // Stay slightly off the physical end stops.
    public static final double MAX_TURRET_ANGLE_RAD =
            TURRET_TRAVEL_RAD / 2.0 - Math.toRadians(2);

    // =====================================
    // TRACKING
    // =====================================

    // Aim ahead by this many seconds of target motion (0 = off).
    public static final double LEAD_TIME_SEC = 0.0;

    // Estimated turret speed, used only for isOnTarget().
    // Placeholder, so measure it on the robot and update.
    public static final double SERVO_SPEED_RAD_PER_SEC = 8.0;

    // Manual jog speed at full stick.
    public static final double JOG_SPEED_RAD_PER_SEC =
            Math.toRadians(120);

    public static final double ON_TARGET_TOL_RAD =
            Math.toRadians(2);

    // =====================================
    // CAMERA AIM TRIM (Limelight mounted on the turret)
    // =====================================

    // tx (degrees) the camera reads when the shooter is truly lined up. Absorbs the
    // camera's offset from the shooter axis. Tune it by aiming by hand and reading tx.
    public static final double AIM_OFFSET_DEG = 0;

    // Fraction of the camera error added to the trim per new frame. Keep it small:
    // camera frames are ~50-100 ms old and the servos have lag.
    public static final double VISION_GAIN = 0.2;

    // +1 normally. Flip to -1 if the trim runs away instead of settling.
    public static final double VISION_SIGN = 1;

    public static final double VISION_DEADBAND_RAD = Math.toRadians(0.3);

    // Only trust the camera once the turret has caught up with its command.
    public static final double VISION_SETTLED_RAD = Math.toRadians(3);

    // The camera can never pull the aim further than this from the pose-based aim.
    public static final double MAX_VISION_TRIM_RAD = Math.toRadians(15);

    // =====================================
    // TURRET OFFSET
    // =====================================

    // Relative to the robot localization center.
    public static final double OFFSET_X = 0;
    public static final double OFFSET_Y = 0;

    // =====================================
    // GOAL LOCATIONS
    // =====================================
    // Inches to shift the aim point toward field center (tune this; negative = away)
    public static final double AIM_SHIFT_IN = 0;

    // Goal = the center of the UP CELL's opening, from the official field CAD (2026-11-30).
    // A = the audience-side CELL when it's up, B = the far-side CELL when it's up.
    // The HIVE is mirrored left/right, so Blue x = field width - Red x, same y.
    // Mirrored on our 141.5 in. Pedro field like every other pose (CAD is 141.348; the 0.08 in.
    // difference per side is too small to matter).
    // (Old values were 144-in. field numbers scaled by 0.9826: x 58.96, y 54.04 / 83.52.)
    private static final double FIELD_WIDTH = 141.5;

    private static final double RED_GOAL_X = 57.93 + AIM_SHIFT_IN;
    private static final double GOAL_A_Y = 56.84;
    private static final double GOAL_B_Y = 84.50;

    public static final Pose RED_GOAL_A =
            new Pose(RED_GOAL_X, GOAL_A_Y);

    public static final Pose RED_GOAL_B =
            new Pose(RED_GOAL_X, GOAL_B_Y);

    public static final Pose BLUE_GOAL_A =
            new Pose(FIELD_WIDTH - RED_GOAL_X, GOAL_A_Y);

    public static final Pose BLUE_GOAL_B =
            new Pose(FIELD_WIDTH - RED_GOAL_X, GOAL_B_Y);

    public static Pose[] getGoals(Alliance alliance) {

        return alliance == Alliance.RED
                ? new Pose[]{RED_GOAL_A, RED_GOAL_B}
                : new Pose[]{BLUE_GOAL_A, BLUE_GOAL_B};
    }

    // =====================================
    // AUTOMATIC GOAL SWITCHING
    // =====================================

    // The HIVE's center line (the pivots are at y = 70.67 in the CAD).
    // Was 68.78, the halfway point between the old goal values.
    public static final double GOAL_SWITCH_Y = 70.67;

    public static final double GOAL_SWITCH_MARGIN = 4;

}
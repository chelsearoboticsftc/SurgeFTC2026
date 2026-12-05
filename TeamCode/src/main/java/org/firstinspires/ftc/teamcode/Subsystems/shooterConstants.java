package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.utils.LookupTable;

public class shooterConstants {
    //Add subsystem constants here.  Use this to avoid magic numbers
    public static final int SHOOTER_MOTOR_THRESHOLD = 5;
    // How close (ticks/s) the real speed must be to the target to count as "at speed".
    // isAtSpeed() uses this one (not SHOOTER_MOTOR_THRESHOLD above, which isn't used anywhere).
    // Starting guess (~3% of 1325). Set it from the wobble you measure in Shooter Value Test.
    public static final double SHOOTER_MOTOR_VELOCITY_TOLERANCE = 40;
    public static final DcMotor.ZeroPowerBehavior SHOOTER_MOTOR_ZERO_POWER_BEHAVIOR = DcMotor.ZeroPowerBehavior.FLOAT;
    public static final DcMotorSimple.Direction SHOOTER_MOTOR_DIRECTION = DcMotorSimple.Direction.FORWARD;
    public static final double SHOOTER_MOTOR_VELOCITY_P = 4.0;
    public static final double SHOOTER_MOTOR_VELOCITY_I = 0.0;
    public static final double SHOOTER_MOTOR_VELOCITY_D = 0.0;
    public static final double SHOOTER_MOTOR_VELOCITY_F = 13.75;
    public static final int SHOOTER_MOTOR_POSITION_TOLERANCE = 5;
    public static final double SHOOTER_MOTOR_VELOCITY_TICKS_PER_S = 2200;
    public static final int SHOOTER_MOTOR_A_POSITION = 500;
    public static final int SHOOTER_MOTOR_B_POSITION = 1000;
    public static double SHOOTER_MOTOR_POSITION_P = 5.0;
    public static final int SHOOTER_VELOCITY_CONSTANT = 1360;

    // TeleOp: how fast the wheel keeps turning when nobody is holding the shoot trigger.
    // Spinning up from here, instead of from a stop, draws less from the battery and is quicker.
    public static final double SHOOTER_IDLE_VELOCITY = 900;

    // =====================================
    // GATE
    // =====================================

    // PLACEHOLDER: the intake motor's config name. The gate's encoder cable is plugged
    // into that motor's encoder port, so the gate position is read through it.
    public static final String GATE_ENCODER_MOTOR_NAME = "br";

    // Max power the gate may use to hold its position against ball pressure.
    // Raise in small steps if balls push through; higher = more current and heat.
    public static final double GATE_HOLD_POWER = 1;

    // Hold controller: power per tick of position error.
    // Raise if it holds too softly, lower if it oscillates.
    public static final double GATE_KP = 0.01;

    // No correction inside this many ticks, so the gate doesn't buzz.
    public static final int GATE_DEADBAND_TICKS = 3;

    // Use -1 if the encoder count FALLS when the gate is driven with positive power.
    // If the hold pushes the wheel away from its target instead of back, flip this.
    public static final int GATE_ENCODER_SIGN = 1;
}
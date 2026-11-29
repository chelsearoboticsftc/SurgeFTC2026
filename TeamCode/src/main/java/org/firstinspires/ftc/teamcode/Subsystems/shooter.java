package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.Velocity;

public class shooter {
    DcMotorEx shooterMotor;
    DcMotorEx gate;

    // The intake motor object. The gate's encoder cable is plugged into the intake
    // motor's encoder port, so the gate's position is read through this object.
    DcMotorEx gateEncoder;

    // The speed we last asked for, so other code can compare it with the real speed.
    private double targetVelocity = 0;

    // True while the gate wheel is spinning; false while it is holding position.
    private boolean gateSpinning = false;

    // Encoder position the gate wheel is holding.
    private int gateHoldTicks = 0;

    public shooter(HardwareMap hardwareMap) {

        this.shooterMotor = hardwareMap.get(DcMotorEx.class, "shooterMotor");
        this.gate = hardwareMap.get(DcMotorEx.class,"gateMotor");
        this.gateEncoder = hardwareMap.get(DcMotorEx.class, shooterConstants.GATE_ENCODER_MOTOR_NAME);
        gate.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // The gate's own port has no encoder, so it runs open-loop and gateUpdate() holds it.
        // Hold wherever the wheel starts. The encoder is not reset, because that would
        // change the intake motor's run mode.
        gate.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        gateHoldTicks = gateEncoder.getCurrentPosition();

        shooterMotor.setZeroPowerBehavior(shooterConstants.SHOOTER_MOTOR_ZERO_POWER_BEHAVIOR);

        shooterMotor.setDirection(shooterConstants.SHOOTER_MOTOR_DIRECTION);

        shooterMotor.setVelocityPIDFCoefficients(

                shooterConstants.SHOOTER_MOTOR_VELOCITY_P,
                shooterConstants.SHOOTER_MOTOR_VELOCITY_I,
                shooterConstants.SHOOTER_MOTOR_VELOCITY_D,
                shooterConstants.SHOOTER_MOTOR_VELOCITY_F);
    }
    public void SetShooterVelocity() {
        SetShooterVelocity(shooterConstants.SHOOTER_VELOCITY_CONSTANT);
    }
    public void SetShooterVelocity(double velocity) {
        targetVelocity = velocity;
        shooterMotor.setVelocity(velocity);
    }

    /** The shooter's real speed right now, in encoder ticks per second. */
    public double getVelocity() {
        return shooterMotor.getVelocity();
    }

    /** The speed we asked for with SetShooterVelocity. */
    public double getTargetVelocity() {
        return targetVelocity;
    }

    public boolean isAtSpeed() {
        return getTargetVelocity() > 0
                && Math.abs(getVelocity() - getTargetVelocity()) <= shooterConstants.SHOOTER_MOTOR_VELOCITY_TOLERANCE;

    }

    /** Change the velocity PIDF values while running (for tuning in Shooter Value Test). */
    public void setPIDF(double p, double i, double d, double f) {
        shooterMotor.setVelocityPIDFCoefficients(p, i, d, f);
    }

    public void init() {

    }
    public double getShooterVelocity() {
        return shooterMotor.getVelocity();
    }

    /**
     * Gate control.
     * Nonzero power: spin the gate wheel at that power (forward or reverse).
     * Zero: stop spinning and hold the wheel at wherever it is.
     * gateUpdate() must also be called every loop for the hold to work.
     */
    public void gateSetPower(double power) {

        if (power != 0) {
            gateSpinning = true;
            gate.setPower(power);

        } else if (gateSpinning) {
            // Stop right away, then hold the current position (gateUpdate does the holding).
            gateSpinning = false;
            gate.setPower(0);
            gateHoldTicks = gateEncoder.getCurrentPosition();
        }
    }

    /** Call every loop (TeleOp and auto). Holds the gate wheel in place whenever it isn't spinning. */
    public void gateUpdate() {

        if (gateSpinning) return;

        int error = gateHoldTicks - gateEncoder.getCurrentPosition();

        double p = 0;

        if (Math.abs(error) > shooterConstants.GATE_DEADBAND_TICKS) {
            p = shooterConstants.GATE_KP * error * shooterConstants.GATE_ENCODER_SIGN;
            p = Math.max(-shooterConstants.GATE_HOLD_POWER,
                    Math.min(shooterConstants.GATE_HOLD_POWER, p));
        }

        gate.setPower(p);
    }

    public boolean isGateSpinning() {
        return gateSpinning;
    }

    /** Gate encoder position (read through the intake motor's port), for telemetry. */
    public int getGatePosition() {
        return gateEncoder.getCurrentPosition();
    }

}
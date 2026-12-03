package org.firstinspires.ftc.teamcode.TeleOps;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.teamcode.Subsystems.Flower;
import org.firstinspires.ftc.teamcode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.Subsystems.Limelight;
import org.firstinspires.ftc.teamcode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.Subsystems.TurretConstants.Alliance;
import org.firstinspires.ftc.teamcode.Subsystems.shooter;
import org.firstinspires.ftc.teamcode.Subsystems.shooterTable;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * Shooter Table Calibration: find the best flywheel speed at each shooterTable distance.
 *
 * The robot sits on one of 4 test spots (one per table distance), facing the Blue wall
 * (heading 0), straight in line with the Blue far CELL. The turret aims by itself.
 *
 * Tape the spots once. Robot center is 57.93 in. from the Blue wall, and the robot's
 * far-wall edge is this far from the far wall:
 *   spot 1 (33 in.): 16 in.    spot 2 (40 in.): 9 in.
 *   spot 3 (46 in.):  3 in.    spot 4 (49 in.): touching the far wall
 *
 * gamepad1:
 *   Y  = next spot (sets the robot pose; put the robot there first)
 *   X  = speed +40 (starts at the table's speed for the spot; Y resets it)
 *   A  = shoot: spin up, wait until at speed, feed for FEED_MS, stop. A again cancels.
 *   left trigger = intake (reload), right trigger = intake reverse
 *
 * Each volley is written to the screen and to the robot log (tag "ShooterCal").
 * Count how many go in and write it next to each line. When done, put the best
 * speed for each distance into shooterTable.FLYWHEEL_VELOCITY.
 */
@TeleOp(name = "Shooter Table Calibration", group = "Test")
public class ShooterTableCalibration extends OpMode {

    // ===== Test settings =====
    private static final double[] SPOT_DISTANCES = {33, 40, 46, 49};   // = shooterTable DISTANCE_IN
    private static final double SPEED_STEP = 40;                        // X adds this
    private static final long SPIN_UP_TIMEOUT_MS = 3000;
    private static final long FEED_MS = 3000;                           // long enough for 4 balls
    private static final int LOG_LINES_SHOWN = 8;

    // Blue far CELL (same numbers as TurretConstants: 141.5 field, Red goal x 57.93, far CELL y 84.50).
    private static final double GOAL_X = 141.5 - 57.93;
    private static final double GOAL_Y = 84.50;
    private static final Alliance ALLIANCE = Alliance.BLUE;

    private Follower follower;
    private shooter shooter;
    private Intake intake;
    private Flower flower;
    private Turret turret;
    private Limelight limelight;
    private VoltageSensor battery;

    private int spot = 0;
    private double speedAdded = 0;   // how much X has added to the table's speed

    private enum State { IDLE, SPINNING_UP, FEEDING }
    private State state = State.IDLE;
    private final ElapsedTime timer = new ElapsedTime();
    private double shotSpeed = 0;
    private double shotDistance = 0;
    private String spinUpResult = "";
    private double lowestWhileFeeding = 0;
    private double batteryAtShot = 0;
    private int volley = 0;
    private final List<String> log = new ArrayList<>();

    /** Where the robot center goes for a spot: straight toward the far wall from the far CELL. */
    private static Pose spotPose(int i) {
        return new Pose(GOAL_X, GOAL_Y + SPOT_DISTANCES[i], 0);
    }

    private double tableSpeed(double distance) {
        return shooterTable.forDistance(distance).flywheelVelocity;
    }

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        shooter = new shooter(hardwareMap);
        intake = new Intake(hardwareMap);
        flower = new Flower(hardwareMap);
        turret = new Turret(hardwareMap);
        limelight = new Limelight(hardwareMap, telemetry);
        limelight.start();
        battery = hardwareMap.voltageSensor.iterator().next();

        intake.intakeServoUp();
        flower.flowerServosUp();
        follower.setPose(spotPose(spot));
        follower.update();
    }

    @Override
    public void init_loop() {
        telemetry.addLine("Put the robot on spot 1, facing the Blue wall, then press PLAY.");
        telemetry.addData("Spot 1 robot center", "x=%.2f y=%.2f", spotPose(0).x(), spotPose(0).y());
        telemetry.update();
    }

    @Override
    public void start() {
        intake.intakeServoDown();
    }

    @Override
    public void loop() {
        follower.update();
        Pose robot = follower.pose();

        // Turret aims at the goal the whole time, with the camera trim (same as BaseAuto).
        Velocity v = follower.velocity();
        turret.aimAtGoal(robot, v.omega, v.vx, v.vy, ALLIANCE);
        int goal = turret.getCurrentGoal();
        if (goal >= 0) {
            boolean audienceCell = goal == 0;
            double tx = limelight.newAimTx(
                    Limelight.cellTagMin(false, audienceCell),
                    Limelight.cellTagMax(false, audienceCell));
            if (!Double.isNaN(tx)) turret.applyVisionError(tx);
        }

        double distance = Turret.distanceToTarget(robot, turret.pickGoal(robot, ALLIANCE));
        double speed = tableSpeed(SPOT_DISTANCES[spot]) + speedAdded;

        // ----- Buttons -----
        if (state == State.IDLE && gamepad1.yWasPressed()) {
            spot = (spot + 1) % SPOT_DISTANCES.length;
            speedAdded = 0;
            follower.setPose(spotPose(spot));
        }
        if (state == State.IDLE && gamepad1.xWasPressed()) {
            speedAdded += SPEED_STEP;
        }
        if (gamepad1.aWasPressed()) {
            if (state == State.IDLE) {
                shotSpeed = speed;
                shotDistance = distance;
                batteryAtShot = battery.getVoltage();
                shooter.SetShooterVelocity(shotSpeed);
                timer.reset();
                state = State.SPINNING_UP;
            } else {
                stopShooting();
                addLog(String.format("#%d cancelled", volley + 1));
            }
        }

        // ----- Shooting -----
        if (state == State.SPINNING_UP) {
            boolean ready = shooter.isAtSpeed();
            if (ready || timer.milliseconds() > SPIN_UP_TIMEOUT_MS) {
                spinUpResult = ready
                        ? String.format("%.1fs", timer.seconds())
                        : "TIMEOUT";
                lowestWhileFeeding = shooter.getVelocity();
                feed(1);
                timer.reset();
                state = State.FEEDING;
            }
        } else if (state == State.FEEDING) {
            lowestWhileFeeding = Math.min(lowestWhileFeeding, shooter.getVelocity());
            if (timer.milliseconds() > FEED_MS) {
                stopShooting();
                volley++;
                addLog(String.format("#%d spot %d  %.1f in  speed %.0f  spin-up %s  low %.0f  %.1f V",
                        volley, spot + 1, shotDistance, shotSpeed, spinUpResult,
                        lowestWhileFeeding, batteryAtShot));
            }
        } else {
            // Reload (same as the match TeleOp's gamepad1 triggers)
            if (gamepad1.left_trigger > 0) {
                intake.setMotorPower(1);
                intake.setIndexPower(1);
            } else if (gamepad1.right_trigger > 0) {
                intake.setMotorPower(-1);
                intake.setIndexPower(0);
            } else {
                intake.setMotorPower(0);
                intake.setIndexPower(0);
            }
        }
        shooter.gateUpdate();

        // ----- Telemetry -----
        telemetry.addData("Spot", "%d of %d  (table distance %.0f in.)   Y = next spot",
                spot + 1, SPOT_DISTANCES.length, SPOT_DISTANCES[spot]);
        telemetry.addData("Distance (pose)", "%.1f in.", distance);
        telemetry.addData("Speed", "%.0f  (table %+.0f)   X = +40",
                speed, speedAdded);
        telemetry.addData("State", state == State.IDLE ? "ready   A = shoot" : state + "   A = cancel");
        telemetry.addData("Shooter target / actual", "%.0f / %.0f",
                shooter.getTargetVelocity(), shooter.getVelocity());
        telemetry.addData("Turret on target", turret.isOnTarget());
        telemetry.addData("Goal tags seen", limelight.getAimTagCount());
        telemetry.addData("Battery", "%.1f V", battery.getVoltage());
        telemetry.addLine("--- volleys (write down how many went in) ---");
        for (int i = Math.max(0, log.size() - LOG_LINES_SHOWN); i < log.size(); i++) {
            telemetry.addLine(log.get(i));
        }
        telemetry.update();
    }

    private void feed(double power) {
        shooter.gateSetPower(power);
        intake.setMotorPower(power);
        intake.setIndexPower(power);
    }

    private void stopShooting() {
        feed(0);
        shooter.SetShooterVelocity(0);
        state = State.IDLE;
    }

    private void addLog(String line) {
        log.add(line);
        RobotLog.ii("ShooterCal", line);
    }

    @Override
    public void stop() {
        stopShooting();
        limelight.stop();
    }
}

package org.firstinspires.ftc.teamcode.TeleOps;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.pedropathing.paths.Path;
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

import static com.pedropathing.api.Paths.line;

/**
 * Shooter Table Calibration: find the best flywheel speed at each shooterTable distance.
 *
 * The robot sits on a test spot facing the Blue wall (heading 0). The turret aims by itself.
 *
 * Spots go from farthest to closest, starting against the far wall:
 *   spot 1: 49 in.   touching the far wall
 *   spot 2: 46 in.   robot's far-wall edge 3 in. from the far wall
 *   spot 3: 40 in.   9 in. from the far wall
 *   spot 4: 33 in.   16 in. from the far wall
 * These are the shooterTable distances, straight out from the far CELL: robot center
 * 57.93 in. from the Blue wall. Each move is a short sideways strafe toward the HIVE.
 * Taping them lets you check the odometry: telemetry shows how far off the robot thinks it is.
 *
 * gamepad1:
 *   Y  = drive to the next spot (Pedro; stops after the last one). A cancels the drive.
 *   X  = speed +40 (starts at the table's speed for the spot; Y resets it)
 *   A  = shoot: spin up, wait until at speed, feed for FEED_MS, stop. A again cancels.
 *   B  = the robot is exactly on this spot's tape: reset the pose to the spot
 *   left trigger = intake (reload), right trigger = intake reverse
 *
 * Each volley is written to the screen and to the robot log (tag "ShooterCal").
 * Count how many go in and write it next to each line. When done, put the best
 * speed for each distance into shooterTable.FLYWHEEL_VELOCITY.
 */
@TeleOp(name = "Shooter Table Calibration", group = "Test")
public class ShooterTableCalibration extends OpMode {

    // ===== Test settings =====
    private static final double SPEED_STEP = 40;                        // X adds this
    private static final long SPIN_UP_TIMEOUT_MS = 3000;
    private static final long FEED_MS = 3000;                           // long enough for 4 balls
    private static final int LOG_LINES_SHOWN = 8;

    // Blue far CELL (same numbers as TurretConstants: 141.5 field, Red goal x 57.93, far CELL y 84.50).
    private static final double GOAL_X = 141.5 - 57.93;
    private static final double GOAL_Y = 84.50;
    private static final Alliance ALLIANCE = Alliance.BLUE;
    private static final Pose FAR_CELL = new Pose(GOAL_X, GOAL_Y);

    // Robot center for each spot, farthest first: straight out from the far CELL at the
    // shooterTable distances (49, 46, 40, 33 in.).
    private static final Pose[] SPOTS = {
            new Pose(GOAL_X, GOAL_Y + 49, 0),    // touching the far wall (y 133.5 on a 141.5 field)
            new Pose(GOAL_X, GOAL_Y + 46, 0),
            new Pose(GOAL_X, GOAL_Y + 40, 0),
            new Pose(GOAL_X, GOAL_Y + 33, 0),
    };

    private Follower follower;
    private shooter shooter;
    private Intake intake;
    private Flower flower;
    private Turret turret;
    private Limelight limelight;
    private VoltageSensor battery;

    private int spot = 0;
    private double speedAdded = 0;   // how much X has added to the table's speed

    private enum State { IDLE, DRIVING, SPINNING_UP, FEEDING }
    private State state = State.IDLE;
    private final ElapsedTime timer = new ElapsedTime();
    private double shotSpeed = 0;
    private double shotDistance = 0;
    private String spinUpResult = "";
    private double lowestWhileFeeding = 0;
    private double batteryAtShot = 0;
    private int volley = 0;
    private final List<String> log = new ArrayList<>();

    /** Distance from a spot to the far CELL (turret axis to CELL, same as the match code). */
    private static double spotDistance(int i) {
        return Turret.distanceToTarget(SPOTS[i], FAR_CELL);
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
        follower.setPose(SPOTS[spot]);
        follower.update();
    }

    @Override
    public void init_loop() {
        telemetry.addLine("Put the robot against the far wall on spot 1, facing the Blue wall, then press PLAY.");
        telemetry.addData("Spot 1 robot center", "x=%.2f y=%.2f", SPOTS[0].x(), SPOTS[0].y());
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
        double speed = tableSpeed(spotDistance(spot)) + speedAdded;

        // ----- Buttons -----
        if (state == State.IDLE && gamepad1.yWasPressed() && spot < SPOTS.length - 1) {
            spot++;
            speedAdded = 0;
            Path leg = line(robot, SPOTS[spot]).constant(SPOTS[spot]);   // keep facing the Blue wall
            follower.follow(leg);
            state = State.DRIVING;
        }
        if (state == State.IDLE && gamepad1.bWasPressed()) {
            follower.setPose(SPOTS[spot]);
        }
        if (state == State.IDLE && gamepad1.xWasPressed()) {
            speedAdded += SPEED_STEP;
        }
        if (gamepad1.aWasPressed()) {
            if (state == State.DRIVING) {
                follower.hold(robot);   // stop where we are
                state = State.IDLE;
            } else if (state == State.IDLE) {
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

        // ----- Driving / shooting -----
        if (state == State.DRIVING) {
            if (!follower.isBusy()) state = State.IDLE;   // arrived (Pedro keeps holding the spot)
        } else if (state == State.SPINNING_UP) {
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
        telemetry.addData("Spot", "%d of %d  (%.1f in. from the far CELL)   %s",
                spot + 1, SPOTS.length, spotDistance(spot),
                spot < SPOTS.length - 1 ? "Y = drive to next spot" : "last spot");
        telemetry.addData("Distance (pose)", "%.1f in.", distance);
        telemetry.addData("Off the spot (pose)", "x %+.1f  y %+.1f in.   (B = on the tape, reset)",
                robot.x() - SPOTS[spot].x(), robot.y() - SPOTS[spot].y());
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

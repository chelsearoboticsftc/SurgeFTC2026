package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import static com.pedropathing.api.Paths.*;
import com.pedropathing.paths.Path;
import org.firstinspires.ftc.teamcode.OpModeStorage;
import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.Subsystems.Limelight;

import org.firstinspires.ftc.teamcode.Subsystems.Flower;
import org.firstinspires.ftc.teamcode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.Subsystems.Turret;
import org.firstinspires.ftc.teamcode.Subsystems.TurretConstants.Alliance;
import org.firstinspires.ftc.teamcode.Subsystems.shooter;
import org.firstinspires.ftc.teamcode.Subsystems.shooterTable;
import com.pedropathing.math.Velocity;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;
import com.pedropathing.ivy.Scheduler;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

import static org.firstinspires.ftc.teamcode.Subsystems.FlowerConstants.flowerDownL;
import static org.firstinspires.ftc.teamcode.Subsystems.FlowerConstants.flowerDownR;
import static org.firstinspires.ftc.teamcode.Subsystems.FlowerConstants.flowerUpL;
import static org.firstinspires.ftc.teamcode.Subsystems.FlowerConstants.flowerUpR;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

public abstract class BaseAuto extends OpMode {
    private Follower follower;
    private final PoseFactory poseFactory = PoseFactory.degrees();
    private List<Pose> points;
    private shooter shooter;
    private Intake intake;
    private Flower flower;
    private Turret turret;
    private Pose startPose;
    private Pose lastPose;
    private int stepCount;
    private Command routine;
    protected enum HeadingStyle {
        LINEAR,
        CONSTANT,
        TANGENT
    }
    protected static final long SPIN_UP_TIMEOUT_MS = 3000;   // max wait for the flywheel before feeding anyway
    protected static final long FEED_MS = 3000;
    protected static final long INTAKE_SETTLE_MS = 300;
    public static final double FIELD_CENTER = 70.75;
    protected abstract Pose startPos();
    protected abstract List<Command> steps();
    protected boolean isRed() {return false;}
    private Limelight limelight;
    private boolean hiveUp = false;
    private int checkedGoal = -1;   // the turret goal the last checkHive() looked at

    protected static final int FRAMES_REQUIRED = 2;
    protected static final long HIVE_SCAN_TIMEOUT_MS = 1000;

    // Tags of the CELL the turret is aiming at (goal 0 = audience-side CELL, 1 = far-side CELL).
    // Before the turret has picked a goal (-1), any tag on our HIVE counts (30-37 red, 38-45 blue).
    protected int hiveTagMin() {
        int goal = turret.getCurrentGoal();
        if (goal < 0) return isRed() ? Limelight.RED_OPPOSITE_MIN : Limelight.BLUE_AUDIENCE_MIN;
        return Limelight.cellTagMin(isRed(), goal == 0);
    }
    protected int hiveTagMax() {
        int goal = turret.getCurrentGoal();
        if (goal < 0) return isRed() ? Limelight.RED_AUDIENCE_MAX : Limelight.BLUE_OPPOSITE_MAX;
        return Limelight.cellTagMax(isRed(), goal == 0);
    }

    /**
     * The alliance as the Turret wants it. Comes from isRed(), so Red autos still just
     * override isRed() and the two can never disagree.
     */
    protected final Alliance alliance() {
        return isRed() ? Alliance.RED : Alliance.BLUE;
    }

    /**
     * Shooter speed for where the robot is right now: shooterTable, by distance to the goal
     * CELL the turret is aiming at (same table as the TeleOps). Called when the shot happens,
     * not when the steps are built, so it uses the shooting spot, not the start pose.
     */
    protected double shooterVelocity() {
        return shooterTable.forCurrentGoal(turret, follower.pose(), alliance()).flywheelVelocity;
    }

    protected Pose pose(double x, double y, double headingDegrees) {
        PoseFactory factory = PoseFactory.degrees();
        if (isRed()) {
            factory = factory.mirrorAroundPoint(FIELD_CENTER, FIELD_CENTER);
        }
        return factory.of(x,y,headingDegrees);
    }
    protected Command intakeOn() {
        return instant(()-> {
                intake.intakeServoDown();   // IntakeConstants.intakeDown
                intake.setMotorPower(1);
                shooter.gateSetPower(-0.5);
                intake.setIndexPower(1);

            }
        );
    }
    protected Command intakeOff() {
        return instant(()-> {
            intake.setMotorPower(0);
            shooter.gateSetPower(0);
            intake.setIndexPower(0);
        });
    }
    protected Command driveTo(double x, double y, double headingDegrees) {
        return driveTo(x, y, headingDegrees, HeadingStyle.LINEAR);
    }
    protected Command driveTo(double x, double y, double headingDegrees, HeadingStyle style) {
        Pose from = lastPose;
        Pose to = pose(x, y, headingDegrees);
        lastPose = to;
        Path leg = line(from, to);
        switch (style) {
            case CONSTANT:
                leg = leg.constant(to);
                break;
            case TANGENT:
                // TODO: lastPose is wrong after a TANGENT leg.
                // tangent() ignores headingDegrees: the robot ends the leg facing the way it
                // drove (from -> to), not the heading we passed in. But lastPose (set above)
                // still remembers headingDegrees, so the NEXT leg starts from a heading the
                // robot doesn't really have. A LINEAR leg after this one would turn from the
                // wrong angle. Fix: in this case, set lastPose's heading to the direction of
                // travel from 'from' to 'to'. (It has to work for Red too.)
                leg = leg.tangent();
                break;
            case LINEAR:
            default:
                leg = leg.linear(from, to);
                break;
        }
        return follow(follower, leg);
    }
    protected Command driveAndIntake(double x, double y, double headingDegrees) {
        return sequential(
            intakeOn(),
            driveTo(x, y, headingDegrees),
            pause(INTAKE_SETTLE_MS)
        );
    }
    // spinUp() / shoot() / shootIfHiveUp() with no number use shooterTable (shooterVelocity()).
    // Pass a number to use a fixed speed instead.
    protected Command spinUp() {
        return spinUp(this::shooterVelocity);
    }
    protected Command spinUp(double velocity) {
        return spinUp(() -> velocity);
    }
    private Command spinUp(DoubleSupplier velocity) {
        return instant(()-> shooter.SetShooterVelocity(velocity.getAsDouble()));
    }
    protected Command shoot() {
        return sequential(
            spinUp(),
            fire()
        );
    }
    protected Command shoot(double velocity) {
        return sequential(
            spinUp(velocity),
            fire()
        );
    }
    protected Command pause(long milliseconds) {
        return waitMs(milliseconds);
    }
    private Command fire() {
        return sequential(
                waitUntil(shooter::isAtSpeed).raceWith(waitMs(SPIN_UP_TIMEOUT_MS)),
                feed(1),
                waitMs(FEED_MS),
                feed(0),
                instant(()->shooter.SetShooterVelocity(0))
        );
    }
    protected Command feed(double power) {
        return instant(() -> {
                shooter.gateSetPower(power);
                intake.setMotorPower(power);
                intake.setIndexPower(power);
            }
        );
    }
    /**
     * Looks for the tags of the CELL the turret is aiming at, for up to HIVE_SCAN_TIMEOUT_MS.
     * hiveUp = true if they're seen in FRAMES_REQUIRED new frames in a row, and the turret is
     * still aiming at the same CELL at the end.
     *
     * Why "seen" means "up": both CELLs' tag stickers lean 30 degrees toward whichever end of
     * the HIVE is up (official field CAD). The turret aims at the CELL on the robot's own end
     * (pickGoal), so from shooting range that CELL's tags are almost face-on when it's up and
     * almost edge-on (not detected) when it's down. Doesn't hold from nearly under the HIVE.
     */
    protected Command checkHive() {
        return sequential(
                instant(() -> {
                    limelight.resetTagScan();
                    hiveUp = false;
                    checkedGoal = turret.getCurrentGoal();
                }),
                waitUntil(() -> limelight.tagSeenInRange(hiveTagMin(), hiveTagMax(), FRAMES_REQUIRED))
                        .raceWith(waitMs(HIVE_SCAN_TIMEOUT_MS)),
                instant(() -> hiveUp = limelight.tagConfirmed(FRAMES_REQUIRED)
                        && turret.getCurrentGoal() == checkedGoal)
        );
    }

    /** Check the HIVE. If the CELL we're aiming at is up, shoot. If not, skip and let the next step run. */
    protected Command shootIfHiveUp() {
        return shootIfHiveUp(this::shooterVelocity);
    }

    protected Command shootIfHiveUp(double velocity) {
        return shootIfHiveUp(() -> velocity);
    }

    private Command shootIfHiveUp(DoubleSupplier velocity) {
        return sequential(
                checkHive(),
                instant(() -> { if (hiveUp) shooter.SetShooterVelocity(velocity.getAsDouble()); }),
                waitUntil(() -> !hiveUp || shooter.isAtSpeed()).raceWith(waitMs(SPIN_UP_TIMEOUT_MS)),
                instant(() -> {
                    if (hiveUp) {
                        shooter.gateSetPower(1);
                        intake.setMotorPower(1);
                        intake.setIndexPower(1);
                    }
                }),
                // Stop feeding early if the turret switches to the other CELL mid-feed.
                waitUntil(() -> !hiveUp || turret.getCurrentGoal() != checkedGoal).raceWith(waitMs(FEED_MS)),
                instant(() -> {
                    if (hiveUp) {
                        shooter.gateSetPower(0);
                        intake.setMotorPower(0);
                        intake.setIndexPower(0);
                    }
                }),
                instant(() -> shooter.SetShooterVelocity(0))
        );
    }
    /** Raise both flower servos. Sets the positions directly, so it works no matter where they were. */
    protected Command flowerUp() {
        return instant(() -> {
            flower.rightFlowerPosSwap(flowerUpR);
            flower.leftFlowerPosSwap(flowerUpL);
        });
    }

    /** Lower both flower servos. */
    protected Command flowerDown() {
        return instant(() -> {
            flower.rightFlowerPosSwap(flowerDownR);
            flower.leftFlowerPosSwap(flowerDownL);
        });
    }
    @Override
    public void init() {
        Scheduler.reset();
        follower = Constants.create(hardwareMap);
        shooter = new shooter(hardwareMap);
        intake = new Intake(hardwareMap);
        intake.intakeServoUp();   // start with the intake up (IntakeConstants.intakeUp)
        flower =new Flower(hardwareMap);
        flower.flowerServosUp();   // start with the flower up
        turret = new Turret(hardwareMap);   // turns the turret to face forward
        startPose = startPos();
        lastPose = startPose;   // the first driveTo starts from the start
        List<Command> plan = steps();
        stepCount = plan.size();
        routine = sequential(plan.toArray(new Command[0]));
        follower.setPose(startPose);
        follower.update();
        limelight = new Limelight(hardwareMap, telemetry);   // constructor already sets pipeline 0
        limelight.start();
    }
    @Override
    public void init_loop() {
        telemetry.addData("ALLIANCE", alliance());
        telemetry.addData(
            "START",
            "x=%.0f y=%.0f facing %.0f°",
            startPose.x(),
            startPose.y(),
            Math.toDegrees(
                (
                    startPose.heading()
                )
            )
        );
        telemetry.update();
    }
    @Override
    public void start() {
        intake.intakeServoDown();   // drop the intake as soon as the match starts (IntakeConstants.intakeDown)
        schedule(routine);
    }

    @Override
    public void loop() {
        follower.update();

        // Keep the turret pointed at our goal the whole auto, whatever the steps are doing.
        // Same call as TeleOpFieldCentric. velocity() is field-relative, which aimAtGoal expects.
        Pose robot = follower.pose();
        Velocity v = follower.velocity();
        turret.aimAtGoal(robot, v.omega, v.vx, v.vy, alliance());

        // Camera aim trim: the Limelight is on the turret, so the goal CELL's tags tell us how far
        // off the aim is. Only acts on new frames that see that CELL's tags; otherwise does nothing.
        int goal = turret.getCurrentGoal();
        if (goal >= 0) {
            boolean audienceCell = goal == 0;
            double tx = limelight.newAimTx(
                    Limelight.cellTagMin(isRed(), audienceCell),
                    Limelight.cellTagMax(isRed(), audienceCell));
            if (!Double.isNaN(tx)) turret.applyVisionError(tx);
        }

        shooter.gateUpdate();
        Scheduler.execute();

        telemetry.addData("Turret on target", turret.isOnTarget());
        telemetry.addData("Turret can reach goal", turret.isTargetReachable());
        telemetry.addData("Vision trim (deg)", "%.1f", Math.toDegrees(turret.getVisionTrimRad()));
        telemetry.addData("Goal tags seen", limelight.getAimTagCount());
        telemetry.addData("HIVE check: aimed CELL up", hiveUp);
        telemetry.addData("Shooter target / actual", "%.0f / %.0f", shooter.getTargetVelocity(), shooter.getVelocity());
        telemetry.addData("Shooter at speed", shooter.isAtSpeed());
        telemetry.update();
    }

    @Override
    public void stop() {
        limelight.stop();
        follower.update();
        OpModeStorage.autonomousEndPose = follower.pose(); //saves your position in that file
    }
}

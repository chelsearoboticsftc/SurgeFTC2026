package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.RobotLog;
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
import static com.pedropathing.ivy.commands.Commands.conditional;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;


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
    private boolean baseStepsReached;   // set by BaseAuto's own steps(): proves every super.steps() was called

    // Our best guess at whether the robot has balls in it: true at the start (preloads) and after
    // intakeOn(), false after a shot feeds. Lets shootIfHiveUp()/shootIfHolding() skip an empty
    // robot right away. It can't tell if the intake picked up fewer balls, or none.
    private boolean holdingBalls = true;

    // Timing: how long the auto has been running, and when each step in the plan finished.
    private final ElapsedTime autoTimer = new ElapsedTime();
    private final ElapsedTime shotTimer = new ElapsedTime();   // times the HIVE check, spin-up and feed
    private int stepsDone = 0;
    private final StringBuilder stepTimes = new StringBuilder();
    private Command routine;
    /** How the robot turns during a driveTo(). */
    protected enum HeadingStyle {
        /** Turn smoothly from the old heading to the new one over the whole drive (the default). */
        LINEAR,
        /** Turn to the new heading and keep facing that way for the whole drive. */
        CONSTANT,
        /** Face the direction it's driving. Ignores the heading you pass in. */
        TANGENT
    }
    protected static final long SPIN_UP_TIMEOUT_MS = 5000;   // max wait for the flywheel before feeding anyway
    protected static final long FEED_MS = 1500;
    protected static final long INTAKE_SETTLE_MS = 300;
    public static final double FIELD_CENTER = 70.75;

    // Robot size, from the tracking point (the robot's center) to each edge, bumpers included.
    // TUNE: not measured yet (16 x 16 in. robot assumed). Used by driveToPark().
    protected static final double ROBOT_FRONT = 8;          // intake end
    protected static final double ROBOT_BACK = 8;
    protected static final double ROBOT_SIDE = 8;           // left and right
    protected static final double INTAKE_REACH = 3.5;       // extra at the front with the intake down

    // Parking in the Blue LOADING ZONE (tape: x 129.77-140.77, y 24.07-46.76, 22.7 in. long).
    // Blue coordinates: Red autos are flipped to the Red LOADING ZONE automatically.
    // x depends on which way the robot faces (see parkX()); y on where the auto started (parkY()).
    protected static final double LOADING_ZONE_Y_MIN = 24.07;  // audience end of the zone
    protected static final double LOADING_ZONE_Y_MAX = 46.76;  // far end of the zone
    protected static final double PARK_WALL_GAP = 1;           // team rule: at least 1 in. off the wall
    // TUNE: how far the robot's body goes into the zone. Partly in is enough for the points,
    // and the rest of the zone is left for our alliance partner.
    protected static final double PARK_DEPTH_IN_ZONE = 5;
    /**
     * Where the robot starts. Write it as {@code return pose(x, y, heading);} using Blue
     * coordinates. The robot must be touching a wall.
     */
    protected abstract Pose startPos();

    /**
     * The auto's route: steps that run one after another, top to bottom.
     * Each step waits for the one before it to finish. Every auto writes it the same way:
     * <pre>
     * protected StepList steps() {
     *     return super.steps().then(
     *             driveTo(...),
     *             shoot());
     * }
     * </pre>
     * super.steps() is the route of the auto you extend (empty if you extend BaseAuto), so a
     * longer auto can extend a shorter one and only add its new steps.
     * <p>
     * Put the final parking moves in park() instead of here, so a longer auto can extend
     * this one without parking in the middle.
     */
    protected StepList steps() {
        baseStepsReached = true;
        return new StepList();
    }

    /**
     * The steps that park the robot. They run after steps(), starting from wherever steps()
     * ended. Written like steps(), but starting from a new, empty list, because a longer auto's
     * parking replaces the parent's parking instead of adding to it:
     * <pre>
     * protected StepList park() {
     *     return new StepList().then(
     *             driveTo(112, 112, 270),   // around the HIVE
     *             driveToPark());
     * }
     * </pre>
     * One step or many, it's written the same way. BaseAuto's version does nothing.
     */
    protected StepList park() {
        return new StepList();
    }

    /**
     * Drive into the LOADING ZONE and park, keeping the robot's heading (no turning). It stops
     * far enough from the Blue wall for that heading that the lowered intake can't hit the wall.
     * It picks the end of the zone on the same side of the field the auto started on:
     * a far-wall start parks at the far end, an audience-wall start at the audience end.
     * Only PARK_DEPTH_IN_ZONE of the robot goes into the zone, leaving room for our partner.
     * Use it as the last step of park(), after any driveTo() needed to get around things:
     * <pre>
     * protected StepList park() {
     *     return new StepList().then(
     *             driveTo(112, 112, 270),   // around the HIVE
     *             driveToPark());
     * }
     * </pre>
     */
    protected Command driveToPark() {
        double heading = Math.toDegrees(lastPose.heading());
        if (isRed()) heading -= 180;   // back to Blue: driveTo() flips it again for Red
        return driveTo(parkX(heading), parkY(heading), heading);
    }

    /**
     * How far toward the Blue wall the robot's center can park, facing this way, so that no part
     * of the robot (the lowered intake included) comes closer than PARK_WALL_GAP to the wall.
     * Facing the wall (0) parks furthest out; side-on (90 or 270) parks closest.
     */
    protected double parkX(double headingDegrees) {
        return 2 * FIELD_CENTER - PARK_WALL_GAP - reach(headingDegrees, 0, true);
    }

    /**
     * Where along the LOADING ZONE the robot's center parks, facing this way, so that only
     * PARK_DEPTH_IN_ZONE of its body is inside the zone, at the end on the auto's start side.
     */
    protected double parkY(double headingDegrees) {
        if (startedOnFarSide()) {
            // far end: the body's audience-side edge is PARK_DEPTH_IN_ZONE inside the zone
            return LOADING_ZONE_Y_MAX - PARK_DEPTH_IN_ZONE + reach(headingDegrees, 270, false);
        }
        // audience end: the body's far-side edge is PARK_DEPTH_IN_ZONE inside the zone
        return LOADING_ZONE_Y_MIN + PARK_DEPTH_IN_ZONE - reach(headingDegrees, 90, false);
    }

    /**
     * How far the robot reaches from its center toward a direction on the field (degrees,
     * 0 = toward the Blue wall, 90 = toward the far wall), when it's facing headingDegrees.
     * withIntake: count the lowered intake on the front.
     */
    private double reach(double headingDegrees, double directionDegrees, boolean withIntake) {
        double a = Math.toRadians(headingDegrees - directionDegrees);
        double front = ROBOT_FRONT + (withIntake ? INTAKE_REACH : 0);
        return Math.max(front * Math.cos(a), -ROBOT_BACK * Math.cos(a)) + ROBOT_SIDE * Math.abs(Math.sin(a));
    }

    /** True if this auto starts on the far side of the field (Blue far wall, or the Red mirror of it). */
    protected boolean startedOnFarSide() {
        double blueY = isRed() ? 2 * FIELD_CENTER - startPose.y() : startPose.y();
        return blueY > FIELD_CENTER;
    }

    /**
     * false = Blue. A Red auto extends the Blue one and returns true here; every pose() and
     * driveTo() is then flipped to the other side of the field automatically.
     */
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

    /**
     * A field position in Blue coordinates (inches, heading in degrees).
     * Flipped automatically for Red autos. Use it in startPos().
     */
    protected Pose pose(double x, double y, double headingDegrees) {
        PoseFactory factory = PoseFactory.degrees();
        if (isRed()) {
            factory = factory.mirrorAroundPoint(FIELD_CENTER, FIELD_CENTER);
        }
        return factory.of(x,y,headingDegrees);
    }
    /**
     * Lower the intake and start the intake and index motors to pick up POLLEN.
     * Also runs the gate backwards a little so balls don't go into the shooter.
     * Doesn't wait: the next step starts right away and the intake keeps running.
     */
    protected Command intakeOn() {
        return instant(()-> {
                intake.intakeServoDown();   // IntakeConstants.intakeDown
                intake.setMotorPower(1);
                shooter.gateSetPower(-0.5);
                intake.setIndexPower(1);
                holdingBalls = true;

            }
        );
    }
    /** Stop the intake, index and gate motors. The intake stays down. */
    protected Command intakeOff() {
        return instant(()-> {
            intake.setMotorPower(0);
            shooter.gateSetPower(0);
            intake.setIndexPower(0);
        });
    }
    /**
     * Drive in a straight line to (x, y), turning smoothly to the heading on the way.
     * Blue coordinates, heading in degrees. Waits until the robot gets there.
     */
    protected Command driveTo(double x, double y, double headingDegrees) {
        return driveTo(x, y, headingDegrees, HeadingStyle.LINEAR);
    }
    /** Same as driveTo(x, y, heading), but you choose how it turns (see HeadingStyle). */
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
    /**
     * intakeOn(), then driveTo(x, y, heading), then a short pause so the last ball gets in.
     * The intake is still running afterwards: call intakeOff() when you're done collecting.
     */
    protected Command driveAndIntake(double x, double y, double headingDegrees) {
        return sequential(
            intakeOn(),
            driveTo(x, y, headingDegrees),
            pause(INTAKE_SETTLE_MS)
        );
    }
    // spinUp() / shoot() / shootIfHiveUp() with no number use shooterTable (shooterVelocity()).
    // Pass a number to use a fixed speed instead.

    /**
     * Start the shooter wheel spinning (speed from shooterTable) and move on right away.
     * <p>
     * You do NOT need this right before shoot(): shoot() already spins up and waits.
     * Use it a step or two EARLIER, before a driveTo(), so the wheel is already fast
     * when you arrive and shoot() doesn't have to wait as long.
     * <p>
     * But don't start it too early: a spinning wheel drains the battery the whole time,
     * and a weaker battery means slower spin-ups and shorter shots later in the match.
     * Aim to start it just early enough to be at speed when you get to the shooting spot
     * (spin-up takes about a second or two; check the "Shooter target / actual" telemetry).
     */
    protected Command spinUp() {
        return spinUp(this::shooterVelocity);
    }
    /** Same as spinUp(), but at a fixed speed instead of the table's. */
    protected Command spinUp(double velocity) {
        return spinUp(() -> velocity);
    }
    private Command spinUp(DoubleSupplier velocity) {
        return instant(()-> shooter.SetShooterVelocity(velocity.getAsDouble()));
    }
    /**
     * Shoot everything we're holding. Does it all:
     * spins up the wheel (speed from shooterTable for where we are),
     * waits until it's at speed (at most SPIN_UP_TIMEOUT_MS),
     * feeds for FEED_MS, then stops the feed and the wheel.
     * <p>
     * No spinUp() needed before it. The turret aims by itself the whole time.
     */
    protected Command shoot() {
        return sequential(
            spinUp(),
            fire()
        );
    }
    /** Same as shoot(), but at a fixed speed instead of the table's. */
    protected Command shoot(double velocity) {
        return sequential(
            spinUp(velocity),
            fire()
        );
    }
    /** Wait this many milliseconds (1000 = 1 second) before the next step. */
    protected Command pause(long milliseconds) {
        return waitMs(milliseconds);
    }
    private Command fire() {
        return sequential(
                instant(() -> shotTimer.reset()),
                waitUntil(shooter::isAtSpeed).raceWith(waitMs(SPIN_UP_TIMEOUT_MS)),
                instant(this::logSpinUp),
                feed(1),
                waitMs(FEED_MS),
                feed(0),
                instant(()->shooter.SetShooterVelocity(0)),
                instant(() -> holdingBalls = false),
                instant(() -> logShot("shoot(): fed for %.1f s", FEED_MS / 1000.0))
        );
    }
    /**
     * Run the gate, intake and index motors at this power (1 = feed balls into the shooter,
     * 0 = stop). Doesn't spin up the shooter: usually you want shoot() instead.
     */
    protected Command feed(double power) {
        return instant(() -> {
                shooter.gateSetPower(power);
                intake.setMotorPower(power);
                intake.setIndexPower(power);
            }
        );
    }
    /**
     * Check whether the CELL we're aiming at is up (takes up to half a second).
     * Nothing happens on its own: shootIfHiveUp() uses the answer. Most autos want
     * shootIfHiveUp() instead, which already includes this check.
     * <p>
     * Details: looks for the tags of the CELL the turret is aiming at, for up to HIVE_SCAN_TIMEOUT_MS.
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
                    shotTimer.reset();
                }),
                waitUntil(() -> limelight.tagSeenInRange(hiveTagMin(), hiveTagMax(), FRAMES_REQUIRED))
                        .raceWith(waitMs(HIVE_SCAN_TIMEOUT_MS)),
                instant(() -> {
                    hiveUp = limelight.tagConfirmed(FRAMES_REQUIRED)
                            && turret.getCurrentGoal() == checkedGoal;
                    logHiveCheck();
                })
        );
    }

    /**
     * Check the HIVE. If the CELL we're aiming at is up, shoot (like shoot()). If it's down,
     * don't shoot and go straight to the next step. No spinUp() or checkHive() needed before it.
     * <p>
     * If the robot is empty (it already shot, and hasn't run intakeOn() since), it skips the
     * whole thing right away, without checking the HIVE.
     */
    protected Command shootIfHiveUp() {
        return shootIfHiveUp(this::shooterVelocity);
    }

    /** Same as shootIfHiveUp(), but at a fixed speed instead of the table's. */
    protected Command shootIfHiveUp(double velocity) {
        return shootIfHiveUp(() -> velocity);
    }

    private Command shootIfHiveUp(DoubleSupplier velocity) {
        return conditional(() -> holdingBalls, checkHiveAndShoot(velocity),
                instant(() -> logShot("shootIfHiveUp(): skipped, the robot is empty")));
    }

    private Command checkHiveAndShoot(DoubleSupplier velocity) {
        return sequential(
                checkHive(),
                instant(() -> {
                    if (hiveUp) {
                        shooter.SetShooterVelocity(velocity.getAsDouble());
                        shotTimer.reset();
                    } else {
                        logShot("shootIfHiveUp(): not shooting, our CELL doesn't look up");
                    }
                }),
                waitUntil(() -> !hiveUp || shooter.isAtSpeed()).raceWith(waitMs(SPIN_UP_TIMEOUT_MS)),
                instant(() -> {
                    if (hiveUp) {
                        logSpinUp();
                        shooter.gateSetPower(1);
                        intake.setMotorPower(1);
                        intake.setIndexPower(1);
                        shotTimer.reset();
                    }
                }),
                // Stop feeding early if the turret switches to the other CELL mid-feed.
                waitUntil(() -> !hiveUp || turret.getCurrentGoal() != checkedGoal).raceWith(waitMs(FEED_MS)),
                instant(() -> {
                    if (hiveUp) {
                        shooter.gateSetPower(0);
                        intake.setMotorPower(0);
                        intake.setIndexPower(0);
                        holdingBalls = false;
                        boolean switched = turret.getCurrentGoal() != checkedGoal;
                        logShot("shootIfHiveUp(): fed for %.1f s%s", shotTimer.seconds(),
                                switched ? " (stopped early: the turret switched to the other CELL)" : "");
                    }
                }),
                instant(() -> shooter.SetShooterVelocity(0))
        );
    }

    /**
     * Seconds after START when shootWhenHiveUp() stops waiting for our CELL to go up, so there's
     * time left for the rest of the auto and parking. The default is 20.
     * <p>
     * Why a method and not a number: a longer auto that extends this one can't change a number
     * written inside the parent's steps(). It can override a method, and the parent's steps()
     * then use the new value. So an 8-ball auto built on a 4-ball one that waits less writes:
     * <pre>
     * protected double stopWaitingForHiveAt() { return 6; }
     * </pre>
     */
    protected double stopWaitingForHiveAt() {
        return 20;
    }

    /**
     * Wait, aimed at our CELL, until it goes up (the HIVE tips), then shoot like shootIfHiveUp().
     * Gives up at stopWaitingForHiveAt() seconds after START without shooting, so the auto can
     * still park. Use it where our CELL starts down:
     * <pre>
     * driveTo(...),          // a normal shooting spot, 33-49 in. from the CELL (not under the HIVE)
     * shootWhenHiveUp(),
     * </pre>
     * If the robot is empty it doesn't wait at all.
     */
    protected Command shootWhenHiveUp() {
        return shootWhenHiveUp(stopWaitingForHiveAt());
    }

    /** Same as shootWhenHiveUp(), but gives up at this many seconds after START (a longer auto can't change it). */
    protected Command shootWhenHiveUp(double giveUpAtSeconds) {
        return sequential(
                instant(() -> {
                    limelight.resetTagScan();
                    shotTimer.reset();
                }),
                // Watch every camera frame for our CELL's tags (they show only when it's up).
                waitUntil(() -> !holdingBalls
                        || limelight.tagSeenInRange(hiveTagMin(), hiveTagMax(), FRAMES_REQUIRED)
                        || autoTimer.seconds() >= giveUpAtSeconds),
                instant(() -> logShot("shootWhenHiveUp(): %s after waiting %.1f s",
                        !holdingBalls ? "the robot is empty"
                                : limelight.tagConfirmed(FRAMES_REQUIRED) ? "our CELL looks up, shooting"
                                : String.format("gave up at %.0f s, not shooting", giveUpAtSeconds),
                        shotTimer.seconds())),
                conditional(() -> holdingBalls && limelight.tagConfirmed(FRAMES_REQUIRED),
                        shootIfHiveUp(), instant(() -> { }))
        );
    }

    /**
     * Shoot (like shoot(), whatever the HIVE is doing), but only if the robot is holding balls.
     * If it's empty (it already shot, and hasn't run intakeOn() since), skip right away.
     * Use it to empty the robot before picking up more: no robot may hold more than 4 (G407).
     */
    protected Command shootIfHolding() {
        return conditional(() -> holdingBalls, shoot(),
                instant(() -> logShot("shootIfHolding(): skipped, the robot is empty")));
    }
    /**
     * Raise both flower servos. Sets the positions directly, so it works no matter where they were.
     * With the flower up, a lowered intake goes limp again (see Intake.update()).
     */
    protected Command flowerUp() {
        return instant(() -> flower.flowerServosUp());
    }

    /**
     * Lower both flower servos. Doesn't wait for them to finish moving.
     * While the flower is down, the intake stays stiff (see Intake.update()).
     */
    protected Command flowerDown() {
        return instant(() -> flower.flowerServosDown());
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
        List<Command> plan = buildPlan();
        stepCount = plan.size();
        holdingBalls = true;   // the 4 preloads
        routine = sequential(timed(plan).toArray(new Command[0]));
        follower.setPose(startPose);
        follower.update();
        limelight = new Limelight(hardwareMap, telemetry);   // constructor already sets pipeline 0
        limelight.start();
    }
    /**
     * steps(), then park(). Stops the auto at INIT, with a message on the Driver Station,
     * if steps() is missing or doesn't start with super.steps().
     */
    private List<Command> buildPlan() {
        String name = getClass().getSimpleName();
        baseStepsReached = false;
        StepList plan = steps();
        if (!baseStepsReached) {
            throw new IllegalStateException(name + ": steps() must start with super.steps()"
                    + " (in " + name + " or a class it extends)");
        }
        if (plan.isEmpty()) {
            throw new IllegalStateException(name + " has no steps: write a steps() method");
        }
        plan.addAll(park());
        return plan;
    }
    /**
     * Each step, followed by a note of when it finished and where the robot was (shown in
     * telemetry and the robot log, tag AutoTime).
     */
    private List<Command> timed(List<Command> plan) {
        List<Command> out = new ArrayList<>();
        for (Command step : plan) {
            out.add(step);
            out.add(instant(() -> {
                stepsDone++;
                double t = autoTimer.seconds();
                stepTimes.append(stepTimes.length() == 0 ? "" : ", ").append(String.format("%.1f", t));
                RobotLog.ii("AutoTime", "%s: step %d of %d done at %.1f s, robot at %s",
                        getClass().getSimpleName(), stepsDone, stepCount, t, whereIsRobot());
            }));
        }
        return out;
    }

    /** The robot's position from odometry, e.g. "x 82.3 y 122.4 heading 270" (field coordinates, degrees). */
    private String whereIsRobot() {
        Pose p = follower.pose();
        double heading = Math.toDegrees(p.heading());
        heading = ((heading % 360) + 360) % 360;   // 0-360
        return String.format("x %.1f y %.1f heading %.0f", p.x(), p.y(), heading);
    }

    // ===== Shot logging (robot log, tag AutoShot) =====

    private void logShot(String format, Object... args) {
        RobotLog.ii("AutoShot", "%s at %.1f s: %s", getClass().getSimpleName(), autoTimer.seconds(),
                String.format(format, args));
    }

    /** What the HIVE check decided, and why. */
    private void logHiveCheck() {
        int goal = turret.getCurrentGoal();
        logShot("HIVE check: CELL %s after %.1f s. Aiming at goal %d (tags %d-%d): %s. "
                        + "Turret on target %b, can reach %b, error %.0f deg, vision trim %.0f deg%s. Robot at %s",
                hiveUp ? "UP" : "not up", shotTimer.seconds(), goal, hiveTagMin(), hiveTagMax(),
                limelight.tagScanSummary(), turret.isOnTarget(), turret.isTargetReachable(),
                Math.toDegrees(turret.getErrorRadians()), Math.toDegrees(turret.getVisionTrimRad()),
                goal != checkedGoal ? ", switched CELL during the check" : "", whereIsRobot());
    }

    /** Whether the flywheel got to speed before feeding. */
    private void logSpinUp() {
        logShot("spin-up: %s after %.1f s (target %.0f, actual %.0f)",
                shooter.isAtSpeed() ? "at speed" : "TIMED OUT, feeding anyway", shotTimer.seconds(),
                shooter.getTargetVelocity(), shooter.getVelocity());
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
        autoTimer.reset();
        RobotLog.ii("AutoTime", "%s: started, robot at %s", getClass().getSimpleName(), whereIsRobot());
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
        intake.update(flower.isDown());   // intake limp only when it's down and the flower is up
        Scheduler.execute();

        telemetry.addData("Time", "%.1f s", autoTimer.seconds());
        telemetry.addData("Steps done", "%d of %d   (finished at: %s)", stepsDone, stepCount, stepTimes);
        telemetry.addData("Holding balls (guess)", holdingBalls);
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

package org.firstinspires.ftc.teamcode.Autos.legacy.original;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.pedropathing.paths.Path;
import org.firstinspires.ftc.teamcode.OpModeStorage;
import com.pedropathing.follower.Follower;

import org.firstinspires.ftc.teamcode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.Subsystems.shooter;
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

@Disabled
@Autonomous
public class RedAudience extends OpMode {
    //shoot once 
    private Follower follower;
    private shooter shooter;
    private Intake intake;
    private final PoseFactory poseFactory = PoseFactory.degrees();
    private static final double SHOOT_VELOCITY = 1600;
    private static final long SPIN_UP_TIMEOUT_MS = 1500;
    private static final long FEED_MS = 5000;

    private final Pose start = poseFactory.of(57, 9, 270);
    private final Pose path1 = poseFactory.of(57, 24, 270);
    private final Pose point2 = poseFactory.of(27, 24, 270);
    private final Pose point3 = poseFactory.of(27, 90, 270);
    public final Pose endpoint = poseFactory.of(8, 90, 270);


    public Path path1() {
        return Paths.line(start, path1).linear(start, path1);
    }

    public Path path2() {
        return Paths.line(path1, point2).linear(path1, point2);
    }

    public Path path3() {
        return Paths.line(point2, point3).linear(point2, point3);
    }

    public Path path4() {
        return Paths.line(point3, endpoint).linear(point3, endpoint);
    }

    private Command autoRoutine() {
        return sequential(
                instant(() -> shooter.SetShooterVelocity(SHOOT_VELOCITY)),
                waitUntil(shooter::isAtSpeed).raceWith(waitMs(SPIN_UP_TIMEOUT_MS)),
                instant(()->shooter.gateSetPower(1)),
                instant(()->intake.setIndexPower(1)),
                instant(()->intake.setMotorPower(1)),
                instant(()->shooter.gateSetPower(1)),
                waitMs(FEED_MS),
                instant(()->shooter.gateSetPower(0)),
                instant(()->intake.setIndexPower(0)),
                instant(()->intake.setMotorPower(0)),
                instant(()->shooter.SetShooterVelocity(0)),
                follow(follower,path1()),
                waitMs(100),
                follow(follower,path2()),
                waitMs(100),
                follow(follower,path3()),
                waitMs(100),
                follow(follower,path4())
        );
    }

    @Override
    public void init() {
        Scheduler.reset();
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        follower.update();
        intake = new Intake(hardwareMap);
        shooter = new shooter(hardwareMap);
        OpModeStorage.autonomousEndPose = endpoint;
    }
    @Override
    public void start() {
        schedule(autoRoutine());
    }
    @Override
    public void loop() {
        follower.update();
        Scheduler.execute();
    }

    @Override
    public void stop() {
        OpModeStorage.autonomousEndPose = follower.pose(); //saves your position in that file
    }



}
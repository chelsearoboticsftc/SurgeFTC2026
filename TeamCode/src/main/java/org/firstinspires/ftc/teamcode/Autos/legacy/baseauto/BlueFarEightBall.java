package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import static com.pedropathing.api.Paths.*;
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
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;


/*  private final Pose start = poseFactory.of(85.75, 133.75, 90);
    private final Pose path1 = poseFactory.of(85.75, 121.75, 90);
    private final Pose point2 = poseFactory.of(131.75, 112.75, 90);
    private final Pose point3 = poseFactory.of(132.3396, 132.3049, 90);
    private final Pose point4 = poseFactory.of(131.75, 112.75, 90);
    private final Pose point5 = poseFactory.of(109.75, 112.75, 90);
    private final Pose point6 = poseFactory.of(115.75, 19.75, 270);
    private final Pose point7 = poseFactory.of(99.75, 16.75, 270);
    private final Pose point8 = poseFactory.of(128.75, 22.75, 270);*/
@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class BlueFarEightBall extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 133.75, 90);
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                driveTo(85.75, 121.75, 90),
                spinUp(),
                shoot(),
                driveTo(131.75, 112.75, 90),
                intakeOn(),
                //intake is down robot is outside the general dimensions
                //need to find cords still for the point
                driveTo(132.34, 132.305, 90),
                pause(2000),
                intakeOff(),
                driveTo(131.75, 112.75, 90),
                driveTo(109.75, 112.75, 90),
                driveTo(115.75, 19.75, 270),
                driveTo(99.75, 16.75, 270),
                spinUp(),
                shoot(),
                driveTo(128.75, 22.75, 270)
        );
    }
}
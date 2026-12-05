package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;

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


public class BlueEightBall_test extends BaseAuto {
    @Override
protected Pose startPos() {
    return pose(85.75, 133.75, 90);
}

    @Override
    protected StepList steps() {
        return super.steps().then(
                spinUp(),
                shoot(),
                driveTo(85.75, 112.75, 90),
                driveTo(133.75, 112.75, 90),
                intakeOn(),
                //intake is down robot is outside the general dimensions
                //need to find cords still for the point
                driveTo(133.75, 133.75, 90),
                pause(2000),
                intakeOff(),
                driveTo(133.75, 112.75, 90),
                driveTo(115.75, 112.75, 90),
                driveTo(115.75, 19.75, 270),
                driveTo(81.5, 19.75, 270),
                driveTo(81.5, 7.75, 270),
                spinUp(),
                shoot(),
                driveTo(81.5, 19.75, 270),
                driveTo(115.75, 19.75, 270),
                driveTo(127.75, 22.75, 270)
        );
    }
}

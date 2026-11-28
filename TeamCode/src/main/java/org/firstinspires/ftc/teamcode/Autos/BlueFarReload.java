package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;
/*    private final Pose start = poseFactory.of(88.75, 130.75, 90);
    private final Pose point1 = poseFactory.of(88.75, 124.75, 90);
    private final Pose point2Start = poseFactory.of(88.75, 124.75, 90);
    private final Pose point2 = poseFactory.of(132.75, 124.75, 90);
    private final Pose point3Start = poseFactory.of(132.75, 124.75, 90);
    private final Pose point3 = poseFactory.of(132.75, 131.75, 90);
    private final Pose point4Start = poseFactory.of(132.75, 131.75, 90);
    private final Pose point4 = poseFactory.of(101.75, 120.75, 90);
    private final Pose point5Start = poseFactory.of(101.75, 120.75, 90);
    private final Pose point5 = poseFactory.of(124.75, 47.75, 90);*/
@Autonomous
public class BlueFarReload extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 130.75, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                spinUp(),
                shoot(),
                driveTo(88.75, 130.75, 90),
                driveTo(88.75, 124.75, 90),
                driveTo(132.75, 124.75, 90),
                intakeOn(),
                driveTo(132.75, 131.75, 90),
                pause(3000),
                intakeOff(),
                driveTo(101.75, 120.75, 90),
                pause(10000),
                spinUp(),
                shoot(),
                driveTo(124.75, 47.75, 90)
        );
    }
}
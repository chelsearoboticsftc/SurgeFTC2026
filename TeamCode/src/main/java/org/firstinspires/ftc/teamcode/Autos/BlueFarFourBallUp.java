package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarFourBallUp extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 132.75, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                spinUp(),
                shoot(),
                pause(3000),
                driveTo(85.75, 119.75, 90),
                driveTo(125.75, 119.75, 90),
                driveTo(125.75, 49.75, 90),
                driveTo(130.75, 49.75, 90)


        );
    }
}
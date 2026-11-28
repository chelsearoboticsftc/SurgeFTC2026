package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarFourBallDown extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 134.75, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                spinUp(),
                shoot(),
                pause(3000),
                driveTo(85.75, 119.75, 90),
                driveTo(125.75, 119.75, 90),
                driveTo(125.75, 23.75, 90),
                driveTo(131.75, 23.75, 90)


        );
    }
}
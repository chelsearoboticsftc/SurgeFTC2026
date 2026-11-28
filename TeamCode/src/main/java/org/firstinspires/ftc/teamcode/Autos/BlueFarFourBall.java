package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarFourBall extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 134.75, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                shoot(),
                pause(3000),
                driveTo(85.75, 119.75, 90),
                driveTo(129.75, 119.75, 90),
                driveTo(129.75, 49.75, 90)


        );
    }
}
package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarSixteenBall extends BaseAuto {
    //Big program, 10 paths, shoots hopefully 4 times.
    @Override
    protected Pose startPos() {
        return pose(84.75, 132.75, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                spinUp(),
                shoot(),
                pause(3000),
                driveTo(84.75, 119.75, 90), //1
                driveTo(132.75, 129.75, 90), //2
                driveTo(80.75, 118.75, 270), //3
                driveTo(80.75, 9.75, 270), //4
                spinUp(),
                shoot(),
                pause(2800),
                driveTo(94.75, 22.75, 270), //5
                driveTo(94.75, 13.75, 270), //6
                spinUp(),
                shoot(),
                pause(2800),
                driveTo(124.75, 65.75, 270), //7
                driveTo(127.75, 93.75, 0), //8
                driveTo(113.75, 125.75, 0), //9
                spinUp(),
                shoot(),
                pause(3000),
                driveTo(129.75, 46.75, 0) //10
                );
    }
}
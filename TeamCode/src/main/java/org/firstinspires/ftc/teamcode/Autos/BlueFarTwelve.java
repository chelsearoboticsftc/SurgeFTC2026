package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarTwelve extends BaseAuto {
    //8 paths, drive only.
    @Override
    protected Pose startPos() {
        return pose(102.7198, 133.2913, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                driveTo(102.737, 125.3653, 90), //1,
                pause(1000),
                shoot(),
                driveTo(131.0212, 125.3291, 90), //2
                intakeOn(),
                driveTo(131.3123, 130.5646, 90), //3
                pause(1000),
                driveTo(82.2853, 122.3843, 90), //4
                intakeOff(),
                spinUp(),
                shootIfHiveUp(),
                driveTo(81.7635, 16.0525, 90), //5
                driveTo(93.9571, 17.5751, 270) //6
//                driveTo(94.1108, 12.3267, 270), //7
//                driveTo(129.6145, 26.8831, 270)

        );
    }
}
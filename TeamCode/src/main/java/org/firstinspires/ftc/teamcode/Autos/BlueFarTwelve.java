package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Autonomous
public class BlueFarTwelve extends BaseAuto {
    // 12 balls: 4 preloaded, 4 from the GARDEN, 4 from the audience-wall FLOWER.
    @Override
    protected Pose startPos() {
        return pose(102.75, 133.5, 90);         // touching the far wall
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                spinUp(),
                driveTo(102.75, 125.25, 90),    //1
                shoot(),
                driveTo(132.5, 125.25, 90),     //2  GARDEN
                intakeOn(),
                driveTo(132.5, 130.5, 90),      //3
                pause(2000),
                intakeOff(),
                spinUp(),
                driveTo(132.5, 125.25, 90),     //3b back straight off the wall
                driveTo(81.25, 122.5, 90),     //4  far shot spot
                shootIfHiveUp(),
                driveTo(81.25, 30, 90),        //5  down the lane
                driveTo(94, 30, 270),        //5  across to the FLOWER side, turning around
                driveTo(94, 25, 270),        //6  in front of the FLOWER
                shootIfHolding(),               //   empty the robot before collecting more
                flowerDown(),
                pause(1000),                     //   let the arm come down
                intakeOn(),
                driveTo(94, 16, 270),        //7  push up to the FLOWER
                pause(2000),
                intakeOff(),
                spinUp(),
                driveTo(94, 25, 270),        //8  back away
                flowerUp(),
                shootIfHiveUp());
    }

    @Override
    protected List<Command> park() {
        return Collections.singletonList(
                driveToPark());                 //12 far end of the LOADING ZONE (we started on the far side)
    }
}
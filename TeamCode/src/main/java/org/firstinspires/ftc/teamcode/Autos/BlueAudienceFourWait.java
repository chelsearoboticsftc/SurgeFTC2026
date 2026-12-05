package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

@Autonomous
public class BlueAudienceFourWait extends BaseAuto {

    @Override
    protected Pose startPos() {
        return pose(110, 8.75, 0);         // touching the audience wall
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                driveTo(110, 20, 0),
                spinUp(),
                shootWhenHiveUp()
        );
    }

    @Override
    protected StepList park() {
        return new StepList().then(
                driveToPark());                 // audience end of the LOADING ZONE (we started on the audience side)
    }
}

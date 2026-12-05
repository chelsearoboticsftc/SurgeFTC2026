package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Collections;
import java.util.List;
@Autonomous
public class BlueAudienceFourWait extends BaseAuto {

    @Override
    protected Pose startPos() {
        return pose(78.75, 8.75, 270);         // touching the far wall
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                driveTo(78.75, 20, 270),
                spinUp(),
                shootWhenHiveUp()
        );
    }

    @Override
    protected List<Command> park() {
        return Collections.singletonList(
                driveToPark());                 //12 far end of the LOADING ZONE (we started on the far side)
    }
}

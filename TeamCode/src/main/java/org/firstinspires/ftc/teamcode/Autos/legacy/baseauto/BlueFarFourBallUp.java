package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;


@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class BlueFarFourBallUp extends BaseAuto {
    @Override
    protected Pose startPos() {
        return pose(85.75, 132.75, 90);
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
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
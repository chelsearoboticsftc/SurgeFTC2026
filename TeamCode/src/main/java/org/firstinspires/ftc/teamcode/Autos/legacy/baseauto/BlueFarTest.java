package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Collections;

//private final Pose start = poseFactory.of(85.75, 133.75, 270);
//private final Pose path1 = poseFactory.of(85.75, 109.75, 270);
@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class BlueFarTest extends BaseAuto {

    @Override
    protected Pose startPos() {
        return pose(85.75, 133.75, 270);
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                driveTo(85.75, 109.75, 270)
                //More commands
        );
    }
}

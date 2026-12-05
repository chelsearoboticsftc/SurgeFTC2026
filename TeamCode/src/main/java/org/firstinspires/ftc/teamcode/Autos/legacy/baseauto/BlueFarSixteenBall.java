package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;


@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class BlueFarSixteenBall extends BaseAuto {
    //Big program, 9 paths, shoots hopefully 4 times.
    @Override
    protected Pose startPos() {
        return pose(85.75, 132.75, 0);
    }

    @Override
    protected StepList steps() {
        return super.steps().then(
                spinUp(),
                shoot(),
                driveTo(131.75, 132.75, 0), //1
                intakeOn(),
                driveTo(80.75, 97.75, 270), //2
                intakeOff(),
                driveTo(80.75, 18.75, 270), //3
                spinUp(),
                shoot(),
                pause(500),
                flowerDown(),
                intakeOn(),
                driveTo(94.75, 13.75, 270), //4
                intakeOff(),
                flowerUp(),
                driveTo(124.75, 65.75, 270), //5
                driveTo(125.75, 93.75, 0), //6
                pause(500),
                flowerDown(),
                intakeOn(),
                driveTo(129.75, 93.75, 0), //7
                intakeOff(),
                flowerUp(),
                driveTo(110.75, 117.75, 0), //8
                spinUp(),
                shoot(),
                driveTo(130.75, 46.75, 0) //9
                );
    }
}
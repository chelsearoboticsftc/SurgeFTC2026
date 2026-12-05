package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import org.firstinspires.ftc.teamcode.Autos.BaseAuto;
import org.firstinspires.ftc.teamcode.Autos.StepList;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;


public class BlueTwelveBall extends BaseAuto{
    @Override
    protected Pose startPos() {
        return pose(82.75, 133.75, 0);
    }

    @Override
    protected StepList steps() {
        return super.steps().then(

                shoot(),
                intakeOn(),
                driveTo(130.75,122.3,0),
                pause(3000),
                driveTo(82.75, 118.75, 0),
                shootIfHiveUp(),
                driveTo(82.75, 16.75, 270),
                shoot(),
                driveTo(94.75, 22.75, 270),
                flowerDown(),
                intakeOn(),
                driveTo(94.75, 15.5, 270),
                pause(3000),
                driveTo(109.75, 22.75, 270),
                intakeOff(),
                flowerUp(),
                shoot(),
                driveTo(127.75, 19.75, 270)
        );
    }
}

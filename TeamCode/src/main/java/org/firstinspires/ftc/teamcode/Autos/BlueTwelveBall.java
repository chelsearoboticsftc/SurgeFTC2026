package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;

import java.util.Arrays;
import java.util.List;

public class BlueTwelveBall extends BaseAuto{
    @Override
    protected Pose startPos() {
        return pose (79.75, 133.75, 0);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                shoot(),
                driveTo(130.75,131.15,0),
                intakeOn(),
                driveTo(82.75, 118.75, 0),
                intakeOff()
        );  // List closed here so the project builds. The plan below is still Ben's work in progress.
                //limelight check tip

                //if not tipped {
               //Shoot()
//        driveTo(79.75, 133.75, 0);
//        driveTo(130.75, 133.75, 0);
//        driveTo(82.75, 118.75, 0);
//        driveTo(121.75, 94.75, 0);
//        driveTo(126, 94.75, 0);
//        driveTo(82.75, 118.75, 0);
//        driveTo(82.75, 16.75, 270);
                // }



//                //if tipped{
//                driveTo(82.75, 22.75, 0),
//                driveTo(94.75, 22.75, 270),
//                shoot(),
//                flowerDown(),
//                intakeOn(),
//                driveTo(94.75, 13.75, 270),
//                pause(3000),
//                driveTo(106.75, 22.75, 270),
//                intakeOff(),
//                flowerUp(),
//                shoot(),
//                driveTo(130.75, 22.75, 270)
//    }
//        );
//        (79.75, 133.75, 0);
//
//
//        (130.75, 133.75, 0);
//
//        (82.75, 118.75, 0);

//        (121.75, 94.75, 0);

//        (126, 94.75, 0);
//
//        (82.75, 118.75, 0);

//        (82.75, 16.75, 270);

//        (124.75, 49.75, 270);

    }
}

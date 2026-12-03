package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.Arrays;
import java.util.List;

@Autonomous
public class BlueFarTwelve extends BaseAuto {
    // 12 balls: 4 preloaded, 4 from the GARDEN, 4 from the audience-wall FLOWER.
    @Override
    protected Pose startPos() {
        return pose(102.75, 133.25, 90);
    }

    @Override
    protected List<Command> steps() {
        return Arrays.asList(
                driveTo(102.75, 125.25, 90), //1,
                pause(1000),
                shoot(),
                driveTo(131, 125.25, 90), //2
                intakeOn(),
                driveTo(131.25, 130.5, 90), //3
                pause(1000),
                driveTo(82.25, 122.5, 90), //4
                intakeOff(),
                spinUp(),
                shootIfHiveUp(),
                driveTo(84.25, 30, 90), //5
                driveTo(94, 17.5, 270), //6  lined up in front of the audience-wall FLOWER
                shoot(),   // insurance to make sure we don't have balls if previous shootIfHiveUp() didn't shoot
                // Collect the 4 POLLEN at the FLOWER (same pattern as BlueAudienceFlower)
                flowerDown(),
                intakeOn(),
                driveTo(94, 12.25, 270), //7  push up to the FLOWER
                pause(2000),                     // give the balls time to come in
                spinUp(),                        // head start: the wheel spins up while we back out
                driveTo(94, 23.75, 270),    //8  back away from the FLOWER
                flowerUp(),
                intakeOff(),
                shootIfHiveUp(),                 // balls 9-12 (skips if our CELL is down)

                // In case that was skipped (audience CELL down = far CELL up): go back and shoot there.
                driveTo(84.25, 30, 90),        //9   turn around (reverse of leg 6)       TUNE
                driveTo(82.25, 122.5, 90),  //10  far side, same spot as the 2nd shot  TUNE
                shootIfHiveUp(),

                // Park at the bottom (audience end) of the LOADING ZONE
                driveTo(112, 112, 270),          //11  swing wide of the Blue foot bar      TUNE
                driveTo(129.5, 27, 270)  //12  park                                 TUNE
        );
    }
}
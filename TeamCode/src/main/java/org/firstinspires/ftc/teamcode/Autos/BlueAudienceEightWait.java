package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/**
 * BlueAudienceFourWait, then 4 more from the audience-wall FLOWER: wait for our CELL and shoot
 * the preloads (the four-ball part), collect 4 POLLEN at the FLOWER, come back to the same
 * shooting spot, shoot, and park (BlueAudienceFourWait's park()).
 */
@Autonomous
public class BlueAudienceEightWait extends BlueAudienceFourWait {

    /** Give up waiting for our CELL sooner than the four-ball, to leave time for the FLOWER. */
    @Override
    protected double stopWaitingForHiveAt() {
        return 12;
    }

    @Override
    protected StepList steps() {
        return super.steps().then(          // the four-ball: drive out, wait for our CELL, shoot
                spinUp(),                   // keep the wheel spinning for the next shot
                driveTo(94, 25, 270),       //2  in front of the FLOWER, turning to face it
                shootIfHolding(),           //   if the four-ball gave up waiting, empty the robot first (no more than 4, G407)
                flowerDown(),
                pause(1000),                //   let the arm come down
                intakeOn(),
                driveTo(94, 17, 270),       //3  push up to the FLOWER
                pause(2000),                //   give the balls time to come in
                spinUp(),                   //   in case shootIfHolding() just stopped the wheel
                driveTo(94, 25, 270),       //4  back away
                flowerUp(),
                driveTo(110, 20, 0),        //5  back to the four-ball's shooting spot
                intakeOff(),
                shootIfHiveUp()             //   balls 5-8, if our CELL is still up
        );
    }
}

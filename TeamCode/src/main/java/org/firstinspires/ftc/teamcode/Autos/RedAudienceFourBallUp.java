package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueFarFourBallUp turned 180° around the field center. Starts at (55.75, 8.75) facing 270°.
// Change the route in BlueFarFourBallUp; this class only switches it to Red.
@Autonomous
public class RedAudienceFourBallUp extends BlueFarFourBallUp {
    @Override
    protected boolean isRed() {
        return true;
    }
}

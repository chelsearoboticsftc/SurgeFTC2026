package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueFarFourBallDown turned 180° around the field center. Starts at (55.75, 8.75) facing 270°.
// Change the route in BlueFarFourBallDown; this class only switches it to Red.
@Autonomous
public class RedAudienceFourBallDown extends BlueFarFourBallDown {
    @Override
    protected boolean isRed() {
        return true;
    }
}

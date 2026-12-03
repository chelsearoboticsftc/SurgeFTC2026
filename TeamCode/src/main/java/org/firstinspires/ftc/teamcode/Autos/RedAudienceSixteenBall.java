package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueFarSixteenBall turned 180° around the field center. Starts at (55.75, 8.75) facing 180°.
// Change the route in BlueFarSixteenBall; this class only switches it to Red.
@Autonomous
public class RedAudienceSixteenBall extends BlueFarSixteenBall {
    @Override
    protected boolean isRed() {
        return true;
    }
}

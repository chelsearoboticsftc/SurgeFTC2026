package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueFarTwelve turned 180° around the field center. Starts at (38.75, 8.25) facing 270°.
// Change the route in BlueFarTwelve; this class only switches it to Red.
@Autonomous
public class RedAudienceTwelve extends BlueFarTwelve {
    @Override
    protected boolean isRed() {
        return true;
    }
}

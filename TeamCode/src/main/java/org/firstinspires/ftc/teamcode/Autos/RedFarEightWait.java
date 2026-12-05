package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueAudienceEightWait turned 180° around the field center. Starts at (31.5, 132.75) facing 180°.
// Change the route in BlueAudienceEightWait; this class only switches it to Red.
@Autonomous
public class RedFarEightWait extends BlueAudienceEightWait {
    @Override
    protected boolean isRed() {
        return true;
    }
}

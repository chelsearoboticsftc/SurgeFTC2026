package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueAudienceFourWait turned 180° around the field center. Starts at (31.5, 132.75) facing 180°.
// Change the route in BlueAudienceFourWait; this class only switches it to Red.
@Autonomous
public class RedFarFourWait extends BlueAudienceFourWait {
    @Override
    protected boolean isRed() {
        return true;
    }
}

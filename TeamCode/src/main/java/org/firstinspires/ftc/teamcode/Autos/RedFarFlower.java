package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueAudienceFlower turned 180° around the field center. Starts at (59.75, 132.75) facing 90°.
// Change the route in BlueAudienceFlower; this class only switches it to Red.
@Autonomous
public class RedFarFlower extends BlueAudienceFlower {
    @Override
    protected boolean isRed() {
        return true;
    }
}

package org.firstinspires.ftc.teamcode.Autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueTwelveBall turned 180° around the field center. Starts at (61.75, 7.75) facing 180°.
// Change the route in BlueTwelveBall; this class only switches it to Red.
// BlueTwelveBall is still in progress (no @Autonomous yet), but this Red already shows up.
@Autonomous
public class RedAudienceTwelveBall extends BlueTwelveBall {
    @Override
    protected boolean isRed() {
        return true;
    }
}

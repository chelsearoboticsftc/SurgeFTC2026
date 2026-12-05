package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueAudienceFlower turned 180° around the field center. Starts at (59.75, 132.75) facing 90°.
// Change the route in BlueAudienceFlower; this class only switches it to Red.
@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class RedFarFlower extends BlueAudienceFlower {
    @Override
    protected boolean isRed() {
        return true;
    }
}

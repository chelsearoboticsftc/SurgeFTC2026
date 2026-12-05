package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueTwelveBall turned 180° around the field center. Starts at (61.75, 7.75) facing 180°.
// Change the route in BlueTwelveBall; this class only switches it to Red.
// BlueTwelveBall is still in progress (no @Autonomous yet), but this Red already shows up.
@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class RedAudienceTwelveBall extends BlueTwelveBall {
    @Override
    protected boolean isRed() {
        return true;
    }
}

package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

// BlueFarReload turned 180° around the field center. Starts at (55.75, 10.75) facing 270°.
// Change the route in BlueFarReload; this class only switches it to Red.
@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class RedAudienceReload extends BlueFarReload {
    @Override
    protected boolean isRed() {
        return true;
    }
}

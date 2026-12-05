package org.firstinspires.ftc.teamcode.Autos.legacy.baseauto;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

@Disabled   // hidden from the Driver Station menu (moved to legacy/baseauto 2026-12-05)
@Autonomous
public class RedAudienceEightBall extends BlueFarEightBall {
    @Override
    protected boolean isRed() {
        return true;
    }
}

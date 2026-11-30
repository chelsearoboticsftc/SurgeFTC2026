package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.DigitalChannel;

/**
 * REV Digital LED Indicator: green when it is OK to shoot, red otherwise.
 * Green requires BOTH: distance inside the shooting range AND turret on target.
 */
public class ShootIndicator {

    // Hardware config names (Digital Device entries). Rename to match your config.
    // Per REV: green is the even port (n, e.g. 0), red is the odd port (n+1, e.g. 1).
    private static final String RED_LED = "red";
    private static final String GREEN_LED = "green";

    private final DigitalChannel red;
    private final DigitalChannel green;

    public ShootIndicator(HardwareMap hardwareMap) {
        red = hardwareMap.get(DigitalChannel.class, RED_LED);
        green = hardwareMap.get(DigitalChannel.class, GREEN_LED);

        // The pins default to input, so they must be set to output or nothing lights.
        red.setMode(DigitalChannel.Mode.OUTPUT);
        green.setMode(DigitalChannel.Mode.OUTPUT);

        setReady(false);
    }

    /** Pure logic, so you can also use it to gate the feeder. */
    public static boolean canShoot(shooterTable.Setpoint setpoint, Turret turret) {
        return setpoint.inRange && turret.isOnTarget();
    }

    public void update(shooterTable.Setpoint setpoint, Turret turret) {
        setReady(canShoot(setpoint, turret));
    }

    private void setReady(boolean ready) {
        green.setState(ready);
        red.setState(!ready);
    }
}
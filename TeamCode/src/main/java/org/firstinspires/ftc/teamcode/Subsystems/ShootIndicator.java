package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.LED;


/**
 * REV Digital LED Indicator: green when it is OK to shoot, red otherwise.
 * Green requires BOTH: distance inside the shooting range AND turret on target.
 */
public class ShootIndicator {

    // Hardware config names. Rename to match your robot configuration.
    // If the colors come out swapped, swap these two names (or the pins).
    private static final String RED_LED = "ShootRed";
    private static final String GREEN_LED = "ShootGreen";

    private final LED red;
    private final LED green;

    public ShootIndicator(HardwareMap hardwareMap) {
        red = hardwareMap.get(LED.class, RED_LED);
        green = hardwareMap.get(LED.class, GREEN_LED);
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
        green.enable(ready);
        red.enable(!ready);
    }
}
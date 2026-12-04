package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

public class Flower {
    Servo flowerServoR;
    Servo flowerServoL;
    private double rightServoPos = 0;
    private double leftServoPos = 0;
    public Flower(HardwareMap hardwareMap) {
        this.flowerServoR = hardwareMap.get(Servo.class,"flowerServo");
        this.flowerServoL = hardwareMap.get(Servo.class,"flowerServo2");
    }
    //Swaps the right flower servo from up to down and down to up
    public void flowerToggle() {
        if (!FlowerConstants.flowerToggleVar) {
            flowerServoR.setPosition(FlowerConstants.flowerDownR);
            flowerServoL.setPosition(FlowerConstants.flowerDownL);
            FlowerConstants.flowerToggleVar = true;
        } else {
            flowerServoR.setPosition(FlowerConstants.flowerUpR);
            flowerServoL.setPosition(FlowerConstants.flowerUpL);
            FlowerConstants.flowerToggleVar = false;
        }
    }
    //Puts both flower servos up (FlowerConstants.flowerUpR/L)
    public void flowerServosUp() {
        flowerServoR.setPosition(FlowerConstants.flowerUpR);
        flowerServoL.setPosition(FlowerConstants.flowerUpL);
        FlowerConstants.flowerToggleVar = false;   // false = up, so the next flowerToggle() goes down
    }
    //Puts both flower servos down (FlowerConstants.flowerDownR/L)
    public void flowerServosDown() {
        flowerServoR.setPosition(FlowerConstants.flowerDownR);
        flowerServoL.setPosition(FlowerConstants.flowerDownL);
        FlowerConstants.flowerToggleVar = true;    // true = down, so the next flowerToggle() goes up
    }
    //True while the flower arm is down (Intake.update() uses this)
    public boolean isDown() {
        return FlowerConstants.flowerToggleVar;
    }
    //Resets the flower servos to down
    //(toggleVar = true means "down", so the next flowerToggle() goes up)
    public void resetFlowerR() {
        flowerServoR.setPosition(FlowerConstants.flowerDownR);
        FlowerConstants.flowerToggleVar = true;
    }
    public void resetFlowerL() {
        flowerServoL.setPosition(FlowerConstants.flowerDownL);
        FlowerConstants.flowerToggleVar2 = true;
    }
    public void resetBothFlower() {
        flowerServoL.setPosition(FlowerConstants.flowerDownL);
        FlowerConstants.flowerToggleVar2 = true;
        flowerServoR.setPosition(FlowerConstants.flowerDownR);
        FlowerConstants.flowerToggleVar = true;
    }
    public void rightFlowerPosSwap(double position) {
        flowerServoR.setPosition(position);
    }
    public void leftFlowerPosSwap(double position) {
        flowerServoL.setPosition(position);
    }
    public double getRightFlowerPos() {
        double rightServoPos = flowerServoR.getPosition();
        return rightServoPos;
    }
    public double getLeftFlowerPos() {
        double leftServoPos = flowerServoL.getPosition();
        return leftServoPos;
    }
}

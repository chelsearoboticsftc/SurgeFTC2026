package org.firstinspires.ftc.teamcode.Subsystems;

//import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;


public class Intake {

    //Declare HW objets here

    //Example declare a DcMotorEx object as part of this class called 'motorName'
    DcMotorEx intake;
    DcMotorEx index;
    //Servo intakeServoR;
    Servo intakeServoL;

    public double intakeUp = IntakeConstants.intakeUp;
    public double intakeDown = IntakeConstants.intakeDown;
    public double intakeUp2 = IntakeConstants.intakeUp2;
    public double intakeDown2 = IntakeConstants.intakeDown2;
    public boolean intakeToggleVar = IntakeConstants.intakeToggleVar;

    public Intake(HardwareMap hardwareMap) {
        this.intake = hardwareMap.get(DcMotorEx.class, "intakeMotor");
        intake.setZeroPowerBehavior(IntakeConstants.INTAKE_ZERO_POWER_BEHAVIOR);
        intake.setDirection(IntakeConstants.INTAKE_DIRECTION);
        this.index = hardwareMap.get(DcMotorEx.class,"indexMotor");
        index.setZeroPowerBehavior(IntakeConstants.INDEX_ZERO_POWER_BEHAVIOR);
        index.setDirection(IntakeConstants.INDEX_DIRECTION);
        //this.intakeServoR = hardwareMap.get(Servo.class,"intakeServo2");
        this.intakeServoL = hardwareMap.get(Servo.class,"intakeServo");
    }

    public void setMotorPower(double power) {
        intake.setPower(power);
    }
    public void setIndexPower(double power) {
        index.setPower(power);
    }

    //Intake up and down code (using variables and positions from IntakeConstants)
    public void intakeToggle() {
        if (!intakeToggleVar) {
            //intakeServoR.setPosition(intakeDown);
            intakeServoL.setPosition(intakeDown);
            intakeToggleVar = true;
        }
        else {
            //intakeServoR.setPosition(intakeUp);
            intakeServoL.setPosition(intakeUp);
            intakeToggleVar = false;
        }
    }
    public void setIntakeServoL(double pos){
        intakeServoL.setPosition(pos);
    }
    public void intakeServoReset() {
        //intakeServoR.setPosition(0);
        intakeServoL.setPosition(intakeDown);   // toggleVar = true means "down"
        intakeToggleVar = true;
    }
    public void intakeServoUp() {
        intakeServoL.setPosition(intakeUp);
        intakeToggleVar = false;   // keep intakeToggle() in step
    }
    public void intakeServoDown() {
        intakeServoL.setPosition(intakeDown);
        intakeToggleVar = true;   // keep intakeToggle() in step
    }
}

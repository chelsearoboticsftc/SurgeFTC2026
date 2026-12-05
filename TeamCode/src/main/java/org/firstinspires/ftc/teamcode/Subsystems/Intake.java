package org.firstinspires.ftc.teamcode.Subsystems;

//import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.ServoImplEx;


public class Intake {

    //Declare HW objets here

    //Example declare a DcMotorEx object as part of this class called 'motorName'
    DcMotorEx intake;
    DcMotorEx index;
    //Servo intakeServoR;
    ServoImplEx intakeServoL;

    public double intakeUp = IntakeConstants.intakeUp;
    public double intakeDown = IntakeConstants.intakeDown;
    public double intakeUp2 = IntakeConstants.intakeUp2;
    public double intakeDown2 = IntakeConstants.intakeDown2;
    public boolean intakeToggleVar = IntakeConstants.intakeToggleVar;   // true = intake is down

    // What update() last told the servo: true = PWM on (stiff), false = off (limp), null = not
    // sure (a new position was just set, so update() sends it again).
    private Boolean pwmOn = null;

    public Intake(HardwareMap hardwareMap) {
        this.intake = hardwareMap.get(DcMotorEx.class, "intakeMotor");
        intake.setZeroPowerBehavior(IntakeConstants.INTAKE_ZERO_POWER_BEHAVIOR);
        intake.setDirection(IntakeConstants.INTAKE_DIRECTION);
        this.index = hardwareMap.get(DcMotorEx.class,"indexMotor");
        index.setZeroPowerBehavior(IntakeConstants.INDEX_ZERO_POWER_BEHAVIOR);
        index.setDirection(IntakeConstants.INDEX_DIRECTION);
        //this.intakeServoR = hardwareMap.get(Servo.class,"intakeServo2");
        this.intakeServoL = hardwareMap.get(ServoImplEx.class,"intakeServo");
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
            setServoPosition(intakeDown);
            intakeToggleVar = true;
        }
        else {
            //intakeServoR.setPosition(intakeUp);
            setServoPosition(intakeUp);
            intakeToggleVar = false;
        }
    }
    public void setIntakeServoL(double pos){
        setServoPosition(pos);
    }
    public void intakeServoReset() {
        //intakeServoR.setPosition(0);
        setServoPosition(intakeDown);   // toggleVar = true means "down"
        intakeToggleVar = true;
    }
    public void intakeServoUp() {
        setServoPosition(intakeUp);
        intakeToggleVar = false;   // keep intakeToggle() in step
    }
    public void intakeServoDown() {
        setServoPosition(intakeDown);
        intakeToggleVar = true;   // keep intakeToggle() in step
    }

    /** True while the intake is down. */
    public boolean isDown() {
        return intakeToggleVar;
    }

    /**
     * Call every loop, like shooter.gateUpdate(), with whether the flower arm is down.
     * The intake servo goes limp (PWM off) only when the intake is down and the flower is up,
     * so it rests on the floor for the GARDEN. Any other time it's stiff (PWM on), e.g. at the
     * FLOWER. It only talks to the servo when that changes.
     * <p>
     * IntakeConstants.LIMP_INTAKE_WHEN_DOWN = false turns this off: the servo stays stiff all
     * the time, like before 12-04.
     */
    public void update(boolean flowerDown) {
        boolean wantOn = !IntakeConstants.LIMP_INTAKE_WHEN_DOWN || !(isDown() && !flowerDown);
        if (pwmOn == null || pwmOn != wantOn) {
            if (wantOn) {
                intakeServoL.setPwmEnable();
            } else {
                intakeServoL.setPwmDisable();
            }
            pwmOn = wantOn;
        }
    }

    // Every position change goes through here, so update() re-checks the PWM afterwards
    // (setting a position may turn the PWM back on by itself).
    private void setServoPosition(double pos) {
        intakeServoL.setPosition(pos);
        pwmOn = null;
    }
}

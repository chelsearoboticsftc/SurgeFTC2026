package org.firstinspires.ftc.teamcode.Subsystems;


import com.qualcomm.hardware.limelightvision.*;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.ArrayList;
import java.util.List;
public class Limelight {
    Limelight3A limelight;
    private final Telemetry telemetry;
    public static final int RED_OPPOSITE_MIN = 30, RED_OPPOSITE_MAX = 33;
    public static final int RED_AUDIENCE_MIN = 34, RED_AUDIENCE_MAX = 37;
    public static final int BLUE_OPPOSITE_MIN = 38, BLUE_OPPOSITE_MAX = 41;
    public static final int BLUE_AUDIENCE_MIN = 42, BLUE_AUDIENCE_MAX = 45;

    // =====================================
    // TAG SCAN STATE
    // =====================================

    // Consecutive new camera frames that contained a tag in the scanned ID range.
    private int tagFrames = 0;

    // Timestamp of the last camera frame counted, so each frame is only counted once.
    private double lastFrameTimestamp = -1;

    public Limelight(HardwareMap hardwareMap, Telemetry telemetry){
        this.limelight = hardwareMap.get(Limelight3A.class,"limelight");
        this.telemetry = telemetry;
        limelight.setPollRateHz(100);
        limelight.pipelineSwitch(0);
    }




    // how many degrees back is your limelight rotated from perfectly vertical?
    double limelightMountAngleDegrees = 25.0;

    // distance from the center of the Limelight lens to the floor
    double limelightLensHeightInches = 20.0;

    // distance from the target to the floor
    double goalHeightInches = 60.0;



    //calculate distance
    //double distanceFromLimelightToGoalInches = (goalHeightInches - limelightLensHeightInches) / Math.tan(angleToGoalRadians);

    public void start(){
        limelight.start();

    }
    public void stop(){
        limelight.stop();

    }
    private double getTagDistanceInches(int minId, int maxId){
        LLResult result = limelight.getLatestResult();
        if (result == null || !result.isValid()) return Double.NaN;

        double best = Double.NaN;
        for (LLResultTypes.FiducialResult f : result.getFiducialResults()){
            int id = f.getFiducialId();
            if (id < minId || id > maxId) continue;

            Position pos = f.getTargetPoseCameraSpace().getPosition().toUnit(DistanceUnit.INCH);
            double d = Math.sqrt(pos.x * pos.x + pos.y * pos.y + pos.z * pos.z);
            if (Double.isNaN(best) || d < best) best = d;
        }
        return best;
    }

    // =====================================
    // TAG SCAN (used by the auto hive check)
    // =====================================

    /** Clear the frame counter. Call before starting a new scan. */
    public void resetTagScan() {
        tagFrames = 0;
        lastFrameTimestamp = -1;
    }

    /**
     * Call every loop while scanning. Counts new camera frames in a row that contain
     * a tag with an ID from minId to maxId. True once there are framesRequired in a row.
     */
    public boolean tagSeenInRange(int minId, int maxId, int framesRequired) {

        LLResult result = limelight.getLatestResult();

        if (result != null) {
            double ts = result.getTimestamp();

            // Count each camera frame once, even if the loop runs faster than the camera.
            if (ts != lastFrameTimestamp) {
                lastFrameTimestamp = ts;

                boolean saw = false;

                if (result.isValid()) {
                    for (LLResultTypes.FiducialResult f : result.getFiducialResults()) {
                        int id = f.getFiducialId();
                        if (id >= minId && id <= maxId) {
                            saw = true;
                            break;
                        }
                    }
                }

                tagFrames = saw ? tagFrames + 1 : 0;
            }
        }

        return tagFrames >= framesRequired;
    }

    /** True if the last scan has seen the tag in at least framesRequired frames in a row. */
    public boolean tagConfirmed(int framesRequired) {
        return tagFrames >= framesRequired;
    }


    public void update() {
        LLResult result = limelight.getLatestResult();
        if (result != null && result.isValid()) {
            telemetry.addData("tx", result.getTx());
            telemetry.addData("ty", result.getTy());
            telemetry.addData("distance", result.getBotposeAvgDist());
        } else {
            telemetry.addData("Limelight", "no valid target");
        }
    }


}
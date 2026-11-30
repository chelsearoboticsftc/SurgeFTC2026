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
    public static final int BLUE_AUDIENCE_MIN = 38, BLUE_AUDIENCE_MAX = 41;
    public static final int BLUE_OPPOSITE_MIN = 42, BLUE_OPPOSITE_MAX = 45;

    // =====================================
    // TAG SCAN STATE
    // =====================================

    // Consecutive new camera frames that contained a tag in the scanned ID range.
    private int tagFrames = 0;

    // Timestamp of the last camera frame counted, so each frame is only counted once.
    private double lastFrameTimestamp = -1;

    // =====================================
    // CAMERA AIMING (camera is mounted on the turret)
    // =====================================

    // Ignore camera frames older than this (ms): the turret has moved since.
    public static final double MAX_AIM_STALENESS_MS = 100;

    // Need at least this many tags from the target cell's cluster in view.
    public static final int MIN_AIM_TAGS = 1;

    private double lastAimTimestamp = -1;
    private int lastAimTagCount = 0;

    // =====================================
    // CELL DISTANCE (for the shooter table). FILL THESE IN FROM CAD.
    // While either height is NaN, cellDistanceIn() returns NaN and callers fall back to pose distance.
    // =====================================

    // Height of the camera lens center above the floor (inches).
    public static final double CAMERA_LENS_HEIGHT_IN = Double.NaN;

    // Height of the target cell's tag cluster above the floor (inches).
    public static final double CELL_TAG_HEIGHT_IN = Double.NaN;

    // How far the camera sits IN FRONT of the turret axis, in the direction the turret faces
    // (negative if behind it). Makes the result "turret axis to cell", same as the pose distance.
    public static final double CAMERA_FORWARD_OFFSET_IN = 0;

    // Fraction of each new reading blended into the smoothed distance (1 = no smoothing).
    public static final double DIST_SMOOTHING = 0.4;

    // Keep returning the last good distance this long after the tags are lost (ms).
    public static final double DIST_HOLD_MS = 300;

    private double lastDistTimestamp = -1;
    private double smoothedDistanceIn = Double.NaN;
    private long lastDistanceNs = 0;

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


    // =====================================
    // CAMERA AIMING METHODS
    // =====================================

    /** First tag ID of the target cell's cluster (audienceSide false = opposite side). */
    public static int cellTagMin(boolean red, boolean audienceSide) {
        if (red) return audienceSide ? RED_AUDIENCE_MIN : RED_OPPOSITE_MIN;
        return audienceSide ? BLUE_AUDIENCE_MIN : BLUE_OPPOSITE_MIN;
    }

    /** Last tag ID of the target cell's cluster. */
    public static int cellTagMax(boolean red, boolean audienceSide) {
        if (red) return audienceSide ? RED_AUDIENCE_MAX : RED_OPPOSITE_MAX;
        return audienceSide ? BLUE_AUDIENCE_MAX : BLUE_OPPOSITE_MAX;
    }

    /**
     * Call every loop. Returns the average horizontal angle (degrees, + = target is to the
     * right of where the camera points) of the visible tags with IDs from minId to maxId,
     * but only ONCE per new camera frame. Returns NaN when there is no new, fresh frame
     * with enough tags, so the caller can simply skip it.
     */
    public double newAimTx(int minId, int maxId) {

        LLResult r = limelight.getLatestResult();
        if (r == null || !r.isValid()) return Double.NaN;

        // Use each camera frame once.
        double ts = r.getTimestamp();
        if (ts == lastAimTimestamp) return Double.NaN;
        lastAimTimestamp = ts;

        if (r.getStaleness() > MAX_AIM_STALENESS_MS) return Double.NaN;

        double sum = 0;
        int count = 0;

        for (LLResultTypes.FiducialResult f : r.getFiducialResults()) {
            int id = f.getFiducialId();
            if (id < minId || id > maxId) continue;
            sum += f.getTargetXDegrees();
            count++;
        }

        lastAimTagCount = count;

        return count >= MIN_AIM_TAGS ? sum / count : Double.NaN;
    }

    /**
     * Call every loop. Horizontal distance (inches) from the TURRET AXIS to the target cell,
     * measured by the camera, or NaN if there is no good reading (callers should then use the
     * pose distance). Averages the visible tags of the cell's cluster, smooths the result, and
     * holds the last good value for DIST_HOLD_MS so one missed frame doesn't drop it.
     */
    public double cellDistanceIn(int minId, int maxId) {

        if (Double.isNaN(CAMERA_LENS_HEIGHT_IN) || Double.isNaN(CELL_TAG_HEIGHT_IN)) {
            return Double.NaN;
        }

        LLResult r = limelight.getLatestResult();

        if (r != null && r.isValid() && r.getTimestamp() != lastDistTimestamp) {

            lastDistTimestamp = r.getTimestamp();

            if (r.getStaleness() <= MAX_AIM_STALENESS_MS) {

                double sx = 0, sy = 0, sz = 0;
                int n = 0;

                for (LLResultTypes.FiducialResult f : r.getFiducialResults()) {
                    int id = f.getFiducialId();
                    if (id < minId || id > maxId) continue;

                    Position p = f.getTargetPoseCameraSpace().getPosition().toUnit(DistanceUnit.INCH);
                    sx += p.x;
                    sy += p.y;
                    sz += p.z;
                    n++;
                }

                if (n >= MIN_AIM_TAGS) {

                    double x = sx / n, y = sy / n, z = sz / n;

                    // Straight-line distance camera -> cluster, then remove the height difference
                    // to get the distance along the floor. Camera tilt doesn't matter this way.
                    double straight = Math.sqrt(x * x + y * y + z * z);
                    double dh = CELL_TAG_HEIGHT_IN - CAMERA_LENS_HEIGHT_IN;

                    if (straight > Math.abs(dh)) {

                        double horizontal = Math.sqrt(straight * straight - dh * dh);
                        double d = horizontal + CAMERA_FORWARD_OFFSET_IN;

                        smoothedDistanceIn = Double.isNaN(smoothedDistanceIn)
                                ? d
                                : smoothedDistanceIn + DIST_SMOOTHING * (d - smoothedDistanceIn);

                        lastDistanceNs = System.nanoTime();
                    }
                }
            }
        }

        double ageMs = (System.nanoTime() - lastDistanceNs) / 1e6;

        if (Double.isNaN(smoothedDistanceIn) || ageMs > DIST_HOLD_MS) {
            smoothedDistanceIn = Double.NaN;   // start fresh at the next good reading
            return Double.NaN;
        }

        return smoothedDistanceIn;
    }

    /** Tags from the target cluster seen in the last new frame, for telemetry. */
    public int getAimTagCount() { return lastAimTagCount; }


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
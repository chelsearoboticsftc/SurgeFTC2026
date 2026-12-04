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

    // Need at least this many tags from the target cell's cluster for a camera distance.
    // (Aiming needs a complete mirror pair instead; see newAimTx.)
    public static final int MIN_AIM_TAGS = 1;

    private double lastAimTimestamp = -1;
    private int lastAimTagCount = 0;

    // =====================================
    // CELL DISTANCE (for the shooter table)
    // While either height is NaN, cellDistanceIn() returns NaN and callers fall back to pose distance.
    // =====================================

    // Height of the camera lens center above the tiles (inches). Measured 2026-11-30.
    // The camera is on the turret, tilted up 30 degrees. From 33-49 in. the up CELL's tags are
    // 38-49 degrees above level and the camera sees about +-21 degrees, so the closest shots put
    // the tags at the top edge of the picture. About 40 degrees would center them.
    public static final double CAMERA_LENS_HEIGHT_IN = 12;

    // Height of the target cell's tag cluster above the floor (inches): the UP cell's sticker,
    // from the official field CAD (the down cell's is 35.65). From our end of the field we only
    // see a cell's tags when it's up, so the cluster we measure is always an up cell's.
    // (The sticker is ~0.9 in. closer to the pivot than the opening; small enough to ignore.)
    public static final double CELL_TAG_HEIGHT_IN = 49.67;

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

    // For logging the scan: new frames looked at, how many had a wanted tag, and the tag IDs
    // in the last frame (any tag, wanted or not).
    private int scanFrames = 0;
    private int scanFramesWithTag = 0;
    private String lastFrameIds = "none";

    /** Clear the frame counter. Call before starting a new scan. */
    public void resetTagScan() {
        tagFrames = 0;
        lastFrameTimestamp = -1;
        scanFrames = 0;
        scanFramesWithTag = 0;
        lastFrameIds = "none";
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
                StringBuilder ids = new StringBuilder();

                if (result.isValid()) {
                    for (LLResultTypes.FiducialResult f : result.getFiducialResults()) {
                        int id = f.getFiducialId();
                        ids.append(ids.length() == 0 ? "" : ",").append(id);
                        if (id >= minId && id <= maxId) {
                            saw = true;
                        }
                    }
                }

                tagFrames = saw ? tagFrames + 1 : 0;
                scanFrames++;
                if (saw) scanFramesWithTag++;
                lastFrameIds = ids.length() == 0 ? "none" : ids.toString();
            }
        }

        return tagFrames >= framesRequired;
    }

    /** True if the last scan has seen the tag in at least framesRequired frames in a row. */
    public boolean tagConfirmed(int framesRequired) {
        return tagFrames >= framesRequired;
    }

    /** What the last scan saw, for the log, e.g. "wanted tag in 2 of 14 frames (2 in a row), last frame IDs 39,40". */
    public String tagScanSummary() {
        return String.format("wanted tag in %d of %d frames (%d in a row), last frame IDs %s",
                scanFramesWithTag, scanFrames, tagFrames, lastFrameIds);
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
     * Call every loop. Returns the horizontal angle (degrees, + = target is to the right of
     * where the camera points) of the CENTER of the cluster with IDs from minId to maxId,
     * but only ONCE per new camera frame. Returns NaN when there is no new, fresh frame
     * with enough tags, so the caller can simply skip it.
     *
     * The 4 tags sit in a row in ID order (field setup guide p.18), so tags 1+4 and 2+3 are
     * mirror pairs around the center. Averaging only complete pairs gives the center even when
     * some tags are hidden; averaging whatever is visible would pull the aim toward one end.
     */
    public double newAimTx(int minId, int maxId) {

        LLResult r = limelight.getLatestResult();
        if (r == null || !r.isValid()) return Double.NaN;

        // Use each camera frame once.
        double ts = r.getTimestamp();
        if (ts == lastAimTimestamp) return Double.NaN;
        lastAimTimestamp = ts;

        if (r.getStaleness() > MAX_AIM_STALENESS_MS) return Double.NaN;

        // tx of each tag by its place in the row (0..3), NaN if not seen.
        double[] tx = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
        int count = 0;

        for (LLResultTypes.FiducialResult f : r.getFiducialResults()) {
            int place = f.getFiducialId() - minId;
            if (place < 0 || place > 3 || f.getFiducialId() > maxId) continue;
            tx[place] = f.getTargetXDegrees();
            count++;
        }

        lastAimTagCount = count;

        // Average the midpoints of the mirror pairs we have both halves of.
        double sum = 0;
        int pairs = 0;
        if (!Double.isNaN(tx[0]) && !Double.isNaN(tx[3])) { sum += (tx[0] + tx[3]) / 2; pairs++; }
        if (!Double.isNaN(tx[1]) && !Double.isNaN(tx[2])) { sum += (tx[1] + tx[2]) / 2; pairs++; }

        return pairs > 0 ? sum / pairs : Double.NaN;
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
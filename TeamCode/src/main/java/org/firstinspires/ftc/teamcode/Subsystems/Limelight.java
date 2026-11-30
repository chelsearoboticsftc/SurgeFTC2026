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
    // CAMERA MOUNT (camera is on the turret). Measured on the robot.
    // If either is set to NaN, cellDistanceIn() and the HIVE scan return "no reading",
    // so callers fall back to the pose distance and checkHive() answers "unknown".
    // =====================================

    // Height of the camera lens center above the tiles (inches). Measured 2026-11-30.
    public static final double CAMERA_LENS_HEIGHT_IN = 12;

    // How far the camera is tilted UP from level (degrees). Needed for the HIVE up/down check.
    // Mounted at 30 for now (2026-11-30). With the lens 12 in. up, the up CELL's tags are about
    // 49 degrees above level from 33 in., 43 from 40 in., 38 from 49 in. The camera sees about
    // +-21 degrees, so at 30 the closest shots put the tags at the top edge of the picture.
    // About 40 would center them.
    public static final double CAMERA_PITCH_DEG = 30;

    // =====================================
    // HIVE TAG HEIGHTS (official field CAD, 2026-11-30)
    // Each CELL has one tag sticker (4 tags in a row) on its bottom. Both CELLs' stickers face
    // mostly down, 30 degrees off vertical. The up CELL's sticker is 14 in. higher than the
    // down CELL's, which is how scanUpCell() tells which end of the HIVE is up.
    // =====================================

    public static final double UP_CELL_TAG_HEIGHT_IN = 49.67;
    public static final double DOWN_CELL_TAG_HEIGHT_IN = 35.65;

    // A cluster higher than this belongs to the up CELL (halfway between the two).
    public static final double UP_DOWN_SPLIT_IN = (UP_CELL_TAG_HEIGHT_IN + DOWN_CELL_TAG_HEIGHT_IN) / 2;

    // =====================================
    // CELL DISTANCE (for the shooter table)
    // =====================================

    // Height of the target cell's tag cluster above the floor (inches). We only shoot at the
    // up CELL, so this is the up CELL's sticker. (The sticker is ~0.9 in. closer to the pivot
    // than the CELL opening, horizontally; small enough to ignore for distance.)
    public static final double CELL_TAG_HEIGHT_IN = UP_CELL_TAG_HEIGHT_IN;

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

    // =====================================
    // HIVE UP/DOWN SCAN (by tag height)
    // =====================================

    /** Which CELL of our HIVE is facing up. */
    public enum UpCell { AUDIENCE, FAR, UNKNOWN }

    private double lastScanTimestamp = -1;
    private UpCell scanVote = UpCell.UNKNOWN;
    private int scanFrames = 0;

    // Last measured cluster heights (inches, NaN if not seen), for telemetry.
    private double lastAudienceHeightIn = Double.NaN;
    private double lastFarHeightIn = Double.NaN;

    /** Clear the up/down scan. Call before starting a new scan. */
    public void resetUpCellScan() {
        lastScanTimestamp = -1;
        scanVote = UpCell.UNKNOWN;
        scanFrames = 0;
    }

    /**
     * Call every loop while scanning. Looks at each NEW camera frame once, works out the height
     * of our HIVE's visible tag clusters, and decides which CELL is up. Returns true once
     * framesRequired new frames in a row agreed.
     */
    public boolean scanUpCell(boolean red, int framesRequired) {

        LLResult r = limelight.getLatestResult();

        if (r != null && r.getTimestamp() != lastScanTimestamp) {
            lastScanTimestamp = r.getTimestamp();

            UpCell seen = (r.isValid() && r.getStaleness() <= MAX_AIM_STALENESS_MS)
                    ? upCellInFrame(r, red)
                    : UpCell.UNKNOWN;

            if (seen == UpCell.UNKNOWN) {
                scanFrames = 0;                 // need frames in a row, like tagSeenInRange()
            } else if (seen == scanVote) {
                scanFrames++;
            } else {
                scanVote = seen;
                scanFrames = 1;
            }
        }

        return scanFrames >= framesRequired;
    }

    /** The scan's answer: which CELL is up, or UNKNOWN if fewer than framesRequired frames agreed. */
    public UpCell confirmedUpCell(int framesRequired) {
        return scanFrames >= framesRequired ? scanVote : UpCell.UNKNOWN;
    }

    /**
     * Which CELL is up, from one camera frame. Each visible cluster of OUR HIVE votes:
     * a high cluster (above UP_DOWN_SPLIT_IN) is the up CELL, a low one is the down CELL.
     * If two clusters disagree, or the mount numbers aren't filled in, the answer is UNKNOWN.
     */
    private UpCell upCellInFrame(LLResult r, boolean red) {

        lastAudienceHeightIn = Double.NaN;
        lastFarHeightIn = Double.NaN;

        if (Double.isNaN(CAMERA_LENS_HEIGHT_IN) || Double.isNaN(CAMERA_PITCH_DEG)) {
            return UpCell.UNKNOWN;
        }

        double audSum = 0, farSum = 0;
        int audN = 0, farN = 0;

        for (LLResultTypes.FiducialResult f : r.getFiducialResults()) {
            int id = f.getFiducialId();
            boolean audience = id >= cellTagMin(red, true) && id <= cellTagMax(red, true);
            boolean far = id >= cellTagMin(red, false) && id <= cellTagMax(red, false);
            if (!audience && !far) continue;   // the other alliance's HIVE

            double h = tagHeightIn(f);
            if (audience) { audSum += h; audN++; } else { farSum += h; farN++; }
        }

        if (audN > 0) lastAudienceHeightIn = audSum / audN;
        if (farN > 0) lastFarHeightIn = farSum / farN;

        UpCell fromAudience = audN == 0 ? UpCell.UNKNOWN
                : lastAudienceHeightIn > UP_DOWN_SPLIT_IN ? UpCell.AUDIENCE : UpCell.FAR;
        UpCell fromFar = farN == 0 ? UpCell.UNKNOWN
                : lastFarHeightIn > UP_DOWN_SPLIT_IN ? UpCell.FAR : UpCell.AUDIENCE;

        if (fromAudience == UpCell.UNKNOWN) return fromFar;
        if (fromFar == UpCell.UNKNOWN) return fromAudience;
        return fromAudience == fromFar ? fromAudience : UpCell.UNKNOWN;
    }

    /**
     * Height of one tag above the tiles (inches): the camera's height plus the rise along the
     * line of sight. ty is + when the tag is above the crosshair, so the line of sight is
     * CAMERA_PITCH_DEG + ty above level. The turret only turns the camera left/right, so this
     * works at any turret angle.
     */
    private static double tagHeightIn(LLResultTypes.FiducialResult f) {
        Position p = f.getTargetPoseCameraSpace().getPosition().toUnit(DistanceUnit.INCH);
        double straight = Math.sqrt(p.x * p.x + p.y * p.y + p.z * p.z);
        double up = Math.toRadians(CAMERA_PITCH_DEG + f.getTargetYDegrees());
        return CAMERA_LENS_HEIGHT_IN + straight * Math.sin(up);
    }

    /** Telemetry: last measured height of our audience-side / far-side tag cluster (NaN if not seen). */
    public double getAudienceClusterHeightIn() { return lastAudienceHeightIn; }
    public double getFarClusterHeightIn() { return lastFarHeightIn; }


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
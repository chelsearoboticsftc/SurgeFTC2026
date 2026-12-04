package org.firstinspires.ftc.teamcode.Autos;

import com.pedropathing.ivy.Command;

import java.util.ArrayList;
import java.util.Collections;

/**
 * The list of steps an auto runs, in order. Every auto's steps() is written the same way:
 * <pre>
 * protected StepList steps() {
 *     return super.steps().then(
 *             driveTo(...),
 *             shoot());
 * }
 * </pre>
 * super.steps() is everything the auto you extend already does (nothing, if you extend
 * BaseAuto). then(...) adds your steps after those.
 */
public class StepList extends ArrayList<Command> {
    /** Add these steps after the ones already in the list, and give back the list. */
    public StepList then(Command... steps) {
        Collections.addAll(this, steps);
        return this;
    }
}

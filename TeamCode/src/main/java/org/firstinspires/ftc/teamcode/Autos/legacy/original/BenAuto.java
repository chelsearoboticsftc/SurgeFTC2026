//package org.firstinspires.ftc.teamcode.Autos.legacy.original;
//
//import com.pedropathing.api.Paths;
//import com.pedropathing.ivy.Command;
//import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
//import com.qualcomm.robotcore.eventloop.opmode.OpMode;
//import com.pedropathing.paths.Path;
//import org.firstinspires.ftc.teamcode.OpModeStorage;
//import com.pedropathing.follower.Follower;
//import org.firstinspires.ftc.teamcode.pedro.Constants;
//import com.pedropathing.api.PoseFactory;
//import com.pedropathing.math.Pose;
//import com.pedropathing.ivy.Scheduler;
//import static com.pedropathing.ivy.Scheduler.schedule;
//import static com.pedropathing.ivy.groups.Groups.sequential;
//import static com.pedropathing.ivy.pedro.PedroCommands.follow;
//
//@Autonomous
//public class BenAuto extends OpMode {
//    private Follower follower;
//    private final PoseFactory poseFactory = PoseFactory.degrees();
//
//    private final Pose start = poseFactory.of(56, 8, 90);
//    private final Pose path1 = poseFactory.of(30, 8, 180);
//    private final Pose point2 = poseFactory.of(8, 8, 180);
//    private final Pose point3 = poseFactory.of(8, 8, 180);
//    private final Pose point4 = poseFactory.of(8, 100, 118.4924);
//    private final Pose point4Control1 = poseFactory.of(31.9104, 56.4131, 0);
//
//    public Path path1() {
//        return Paths.line(start, path1).linear(start, path1);
//    }
//
//    public Path path2() {
//        return Paths.line(path1, point2);
//    }
//
//    public Path path3() {
//        return Paths.line(point2, point3).reverseTangent();
//    }
//
//    public Path path4() {
//        return Paths.curve(point3, point4Control1, point4).tangent();
//    }
//    private Command autoRoutine() {
//        return sequential(
//                follow(follower,path1()),
//                follow(follower,path2()),
//                follow(follower,path3()),
//                follow(follower,path4())
//
//                // Add mechanism commands here.
//        );
//    }
//
//    @Override
//    public void init() {
//        Scheduler.reset();
//        follower = Constants.create(hardwareMap);
//        follower.setPose(start);//sets the starting point of your Robot
//        follower.update();
//    }
//    @Override
//    public void start() {
//        schedule(autoRoutine());
//    }
//    @Override
//    public void loop() {
//        follower.update();
//        Scheduler.execute();
//    }
//
//    @Override
//    public void stop() {
//        OpModeStorage.autonomousEndPose = follower.pose(); //saves your position in that file
//    }
//
//
//
//}

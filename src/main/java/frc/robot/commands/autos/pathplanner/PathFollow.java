// package frc.robot.commands.autos.pathplanner;

// import java.util.HashMap;

// import com.pathplanner.lib.auto.AutoBuilder;
// import com.pathplanner.lib.path.PathConstraints;
// import com.pathplanner.lib.path.PathPlannerPath;
// import org.wpilib.driverstation.MatchState;
// import org.wpilib.driverstation.RobotState;
// import org.wpilib.driverstation.Alliance;
// import org.wpilib.driverstation.MatchType;
// import org.wpilib.driverstation.DriverStationErrors;
// import org.wpilib.command2.Command;
// import org.wpilib.command2.Commands;
// import org.wpilib.command2.ParallelCommandGroup;
// import org.wpilib.command2.SequentialCommandGroup;

// public class PathFollow {
//     // private SwerveDrive drive;
//     private String pathName;
//     private boolean doesResetOdo, mirror;
//     private double maxVelocity = 3;
//     private double maxAcceleration = 3;
//     private HashMap<String, Command> eventMap = new HashMap<>();

//     private PathFollow(){

//     }

//     public static VelocityBuilder create(String pathName) {
//         PathFollow pf = new PathFollow();
//         pf.pathName = pathName;
//         return pf.new VelocityBuilder();
//     }
    
//     //FIX THIS
//     public class VelocityBuilder {
//         public AccelarationBuilder withVelocity(double velocity) {
//             PathFollow.this.maxVelocity = velocity;
//             return new AccelarationBuilder();
//         }
//     }
//     public class AccelarationBuilder {
//         public ResetOdoBuilder withAcceleration(double acceleration) {
//             PathFollow.this.maxAcceleration = acceleration;
//             return new ResetOdoBuilder();
//         }
//     }
//     public class ResetOdoBuilder {
//         public MirrorBuilder withResetOdo(boolean doesResetOdo) {
//             PathFollow.this.doesResetOdo = doesResetOdo;
//             return new MirrorBuilder();
//         }
//     }
//     public class MirrorBuilder {
//         public PathBuilder withMirror(boolean mirror) {
//             PathFollow.this.mirror = mirror;
//             return new PathBuilder();
//         }
//     }

//     public class PathBuilder {
//         public Command build(){
//             try {
//                 PathPlannerPath path;
//                 if(mirror){
//                     path = PathPlannerPath.fromPathFile(pathName).mirrorPath();
//                 }else{
//                     path = PathPlannerPath.fromPathFile(pathName);
//                 }

//                 if (doesResetOdo) {
//                     return new SequentialCommandGroup(
//                         AutoBuilder.resetOdom(path.getStartingHolonomicPose().get()),
//                         AutoBuilder.followPath(path)
//                     );
//                 } else {
//                     return AutoBuilder.followPath(path);
//                 }
//             } catch (Exception e) {
//                 DriverStationErrors.reportError("Big oops: " + e.getMessage(), e.getStackTrace());
//                 return Commands.none();
//             }
//         }

//         public PathBuilder addMarker(String name, Command toRun) {
//             eventMap.put(name, toRun);
//             return this;
//         }
//         public PathBuilder addMarker(String name, ParallelCommandGroup toRun) {
//             eventMap.put(name, toRun);
//             return this;
//         }
//     }

        
// }
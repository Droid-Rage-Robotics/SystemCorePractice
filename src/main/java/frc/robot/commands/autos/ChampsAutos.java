// package frc.robot.commands.autos;

// import static org.wpilib.units.Units.*;

// import org.wpilib.command2.Command;
// import org.wpilib.command2.ParallelCommandGroup;
// import org.wpilib.command2.SequentialCommandGroup;
// import org.wpilib.command2.WaitCommand;
// import frc.robot.commands.autos.pathplanner.PathFollow;
// import frc.robot.subsystems.Kicker;
// import frc.robot.subsystems.drive.Drive;
// // import frc.robot.subsystems.drive.SwerveDrive;
// import frc.robot.subsystems.indexer.Indexer;
// import frc.robot.subsystems.intake.Intake;
// import frc.robot.subsystems.intake.Intake.IntakeValue;
// import frc.robot.subsystems.intake.Intake.IntakeValue.WheelVelocity;
// import frc.robot.subsystems.shooter.Shooter;
// import frc.robot.subsystems.shooter.Shooter.ShooterValue;
// import frc.robot.subsystems.vision.maple.Vision;

// public class ChampsAutos {
//     public static Command doubleSide(boolean mirror, Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup(
//             new WaitCommand(3),
//             new ParallelCommandGroup(
//                 PathFollow.create("doubleLeftOne")
//                     .withVelocity(11.0)
//                     .withAcceleration(11.0)
//                     .withResetOdo(true)
//                     .withMirror(mirror)
//                     .build(),

//                 new SequentialCommandGroup(
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),

//             PathFollow.create("doubleLeftTwo")
//                 .withVelocity(13.0)
//                 .withAcceleration(13.0)
//                 .withResetOdo(false)
//                 .withMirror(mirror)
//                 .build(),

//             intake.getIntakeWheel().setTargetVelocityCommand(RPM.zero()),

//             PathFollow.create("doubleLeftThree")
//                 .withVelocity(13.0)
//                 .withAcceleration(13.0)
//                 .withResetOdo(false)
//                 .withMirror(mirror)
//                 .build(),
//             AutoCommands.shooterBeReady(mirror, shooter, 
//                 ShooterValue.AUTO_SHOOT_TRENCH_LEFT_FAR_ONE, ShooterValue.AUTO_SHOOT_TRENCH_RIGHT_FAR_ONE),

//             new ParallelCommandGroup(

//                 PathFollow.create("doubleLeftFour")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)

            
//             ),

//             AutoCommands.resetBot(shooter, indexer, kicker, intake),
//             intake.getIntakeWheel().setTargetVelocityCommand(WheelVelocity.INTAKE),

//             new ParallelCommandGroup(
//                 PathFollow.create("doubleLeftFive")
//                 .withVelocity(13.0)
//                 .withAcceleration(13.0)
//                 .withResetOdo(false)
//                 .withMirror(mirror)
//                 .build(),

//                 new SequentialCommandGroup(
//                     new WaitCommand(3),
//                     AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)
//                 )
//             )
//         );
//     }
    
//     //false = left, true = right
//     public static Command bumpSwoop(String depth, boolean mirror, Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup (
//             new ParallelCommandGroup (
//                 PathFollow.create("TrenchToNeutralLeft" + depth)
//                     .withVelocity(11.0)
//                     .withAcceleration(11.0)
//                     .withResetOdo(true)
//                     .withMirror(mirror)
//                     .build(),

//                 new SequentialCommandGroup(
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),

//             PathFollow.create("NeutralToTrenchLeft" + depth)
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),

//             new ParallelCommandGroup (
//                 PathFollow.create("TrenchToBumpLeft")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)
//             ),

//             AutoCommands.resetBot(shooter, indexer, kicker, intake),

//             PathFollow.create("LeftBumpToNeutralSwoop")
//                 .withVelocity(13.0)
//                 .withAcceleration(13.0)
//                 .withResetOdo(false)
//                 .withMirror(mirror)
//                 .build(),
//             new WaitCommand(0.5),
            
//             new ParallelCommandGroup(
//                 PathFollow.create("LeftBumpToNeutralSwoop2")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.autoShootWithIntake(8, drive, shooter, indexer, kicker,intake)
//            )
//         );
//     }
//     public static Command sideDepot(String depth, boolean mirror, Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup (
//             new ParallelCommandGroup (
//                 PathFollow.create("TrenchToNeutralLeft" + depth)
//                     .withVelocity(11.0)
//                     .withAcceleration(11.0)
//                     .withResetOdo(true)
//                     .withMirror(mirror)
//                     .build(),

//                 new SequentialCommandGroup(
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),

//             new ParallelCommandGroup(
//                 PathFollow.create("NeutralToTrenchLeft" + depth)
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.shooterBeReady(mirror, shooter, 
//                     ShooterValue.AUTO_SHOOT_TRENCH_LEFT_FAR_ONE, ShooterValue.AUTO_SHOOT_TRENCH_RIGHT_FAR_ONE)
//             ),

//             AutoCommands.autoShoot(7, drive, shooter, indexer, kicker,intake),
//             // new WaitCommand(3),
//             AutoCommands.resetBot(shooter, indexer, kicker, intake),


//             new ParallelCommandGroup (
//                 PathFollow.create("TrenchToNeutralLeftSec")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 new SequentialCommandGroup(
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),

//             new ParallelCommandGroup(
//                 PathFollow.create("NeutralToTrenchLeftSec")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.shooterBeReady(mirror, shooter, 
//                     ShooterValue.AUTO_SHOOT_TRENCH_LEFT_FAR_ONE, ShooterValue.AUTO_SHOOT_TRENCH_RIGHT_FAR_ONE)
//             ),
            
//             AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)

//         );
//     }

//     public static Command neutralSwoop(boolean mirror, Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup(
//             new ParallelCommandGroup(
//                 PathFollow.create("TrenchToNeutralSwoopLeft")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(true)
//                     .withMirror(mirror)
//                     .build(),
//                 new SequentialCommandGroup(
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),
//             new ParallelCommandGroup(
//                 PathFollow.create("NeutralSwoopToTrenchLeft")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(mirror)
//                     .build(),
//                 AutoCommands.shooterBeReady(mirror, shooter, 
//                     ShooterValue.AUTO_SHOOT_TRENCH_LEFT_FAR_ONE, ShooterValue.AUTO_SHOOT_TRENCH_RIGHT_FAR_ONE)
//             ),
//             AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)
//         );
//     }

//     public static Command bump(boolean mirror, Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup(
//             new ParallelCommandGroup(
//                 PathFollow.create("Bump1")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(true)
//                     .withMirror(mirror)
//                     .build(),
//                 new SequentialCommandGroup(
//                     new WaitCommand(1.5),
//                     AutoCommands.startPivotCommand(intake),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),
//             new WaitCommand(.5),
//             new ParallelCommandGroup(
//                 PathFollow.create("Bump2")
//                 .withVelocity(13.0)
//                 .withAcceleration(13.0)
//                 .withResetOdo(false)
//                 .withMirror(mirror)
//                 .build(),
//                 intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.STOP),
//                 intake.getPivot().setTargetPositionCommand(IntakeValue.PivotAngle.HALF_TWO),
//                 AutoCommands.shooterBeReady(mirror, shooter, 
//                     ShooterValue.AUTO_SHOOT_TRENCH_LEFT_FAR_ONE, ShooterValue.AUTO_SHOOT_TRENCH_RIGHT_FAR_ONE)
//             ),
//             AutoCommands.autoShoot(6, drive, shooter, indexer, kicker,intake)
//         );
//     }

//     public static Command centerDepot(Drive drive, Intake intake, Indexer indexer, Kicker kicker, Shooter shooter, Vision vision) {
//         return new SequentialCommandGroup(
//             new ParallelCommandGroup(
//                 PathFollow.create("HubToDepot")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(true)
//                     .withMirror(false)
//                     .build(),
//                 new SequentialCommandGroup(
//                     intake.getPivot().setTargetPositionCommand(IntakeValue.PivotAngle.AUTO_DOWN),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             ),
//             new WaitCommand(.5),
//             intake.getPivot().setTargetPositionCommand(IntakeValue.PivotAngle.DOWN),
//             new WaitCommand(.5),

//             new ParallelCommandGroup(
//                 PathFollow.create("HubToDepot2")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(false)
//                     .build(),
//                 new SequentialCommandGroup(
//                     new WaitCommand(1.5),
//                     shooter.setShooterTargetCommand(Shooter.ShooterValue.AUTO_DEPOT),
//                     new WaitCommand(.4),
//                     AutoCommands.index(indexer, kicker),
//                     new WaitCommand(.5),
//                     new ParallelCommandGroup(
//                         AutoCommands.autoWiggleIntake(intake).raceWith(new WaitCommand(7))
//                     )
//                 )
//             ),
//             // new WaitCommand(8), //Remove if wiggling indexer
//             new ParallelCommandGroup(
//                 shooter.setShooterTargetCommand(Shooter.ShooterValue.HOLD),
//                 PathFollow.create("HubToDepot3")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(false)
//                     .build()
//             ),
//             new ParallelCommandGroup(
//                 PathFollow.create("HubToDepot4")
//                     .withVelocity(13.0)
//                     .withAcceleration(13.0)
//                     .withResetOdo(false)
//                     .withMirror(false)
//                     .build(),
//                 new SequentialCommandGroup(
//                     intake.getPivot().setTargetPositionCommand(IntakeValue.PivotAngle.AUTO_DOWN),
//                     new WaitCommand(0.25),
//                     intake.getIntakeWheel().setTargetVelocityCommand(IntakeValue.WheelVelocity.INTAKE)
//                 )
//             )
//             //HubToDepot4
//         );
//     }
// }

// package frc.utility.autos;

// import com.pathplanner.lib.config.PIDConstants;
// import com.pathplanner.lib.controllers.PathFollowingController;
// import com.pathplanner.lib.trajectory.PathPlannerTrajectoryState;
// import org.wpilib.math.controller.PIDController;
// import org.wpilib.math.geometry.Pose2d;
// import org.wpilib.math.geometry.Translation2d;
// import org.wpilib.math.kinematics.ChassisVelocities;
// import org.littletonrobotics.junction.Logger;

// /** PathPlanner holonomic controller with AdvantageKit-visible tracking telemetry. */
// public class HolonomicDriveController implements PathFollowingController {
//     private static final double DEFAULT_PERIOD_SECONDS = 0.02;

//     private final String logKey;
//     private final PIDController xController;
//     private final PIDController yController;
//     private final PIDController rotationController;
//     private boolean enabled = true;

//     public HolonomicDriveController(
//             PIDConstants translationConstants, PIDConstants rotationConstants, String logKey) {
//         this(translationConstants, rotationConstants, logKey, DEFAULT_PERIOD_SECONDS);
//     }

//     public HolonomicDriveController(
//             PIDConstants translationConstants,
//             PIDConstants rotationConstants,
//             String logKey,
//             double periodSeconds) {
//         this.logKey = logKey;

//         xController =
//                 new PIDController(
//                         translationConstants.kP,
//                         translationConstants.kI,
//                         translationConstants.kD,
//                         periodSeconds);
//         xController.setIntegratorRange(-translationConstants.iZone, translationConstants.iZone);

//         yController =
//                 new PIDController(
//                         translationConstants.kP,
//                         translationConstants.kI,
//                         translationConstants.kD,
//                         periodSeconds);
//         yController.setIntegratorRange(-translationConstants.iZone, translationConstants.iZone);

//         rotationController =
//                 new PIDController(
//                         rotationConstants.kP,
//                         rotationConstants.kI,
//                         rotationConstants.kD,
//                         periodSeconds);
//         rotationController.setIntegratorRange(-rotationConstants.iZone, rotationConstants.iZone);
//         rotationController.enableContinuousInput(-Math.PI, Math.PI);
//     }

//     public void setEnabled(boolean enabled) {
//         this.enabled = enabled;
//     }

//     @Override
//     public void reset(Pose2d currentPose, ChassisVelocities currentSpeeds) {
//         xController.reset();
//         yController.reset();
//         rotationController.reset();

//         Logger.recordOutput(logKey + "/ResetPose", currentPose);
//         Logger.recordOutput(logKey + "/ResetSpeeds", currentSpeeds);
//     }

//     @Override
//     public ChassisVelocities calculateRobotRelativeSpeeds(
//             Pose2d currentPose, PathPlannerTrajectoryState targetState) {
//         double xFeedforward = targetState.fieldSpeeds.vx;
//         double yFeedforward = targetState.fieldSpeeds.vy;
//         double rotationFeedforward = targetState.fieldSpeeds.omega;

//         double xFeedback = 0.0;
//         double yFeedback = 0.0;
//         double rotationFeedback = 0.0;

//         if (enabled) {
//             xFeedback = xController.calculate(currentPose.getX(), targetState.pose.getX());
//             yFeedback = yController.calculate(currentPose.getY(), targetState.pose.getY());
//             rotationFeedback =
//                     rotationController.calculate(
//                             currentPose.getRotation().getRadians(),
//                             targetState.pose.getRotation().getRadians());
//         }

//         // ChassisVelocities output =
//         //         ChassisVelocities.fromFieldRelativeSpeeds(
//         //                 xFeedforward + xFeedback,
//         //                 yFeedforward + yFeedback,
//         //                 rotationFeedforward + rotationFeedback,
//         //                 currentPose.getRotation());

//         ChassisVelocities output = 
//                 new ChassisVelocities(
//                         xFeedforward + xFeedback,
//                         yFeedforward + yFeedback,
//                         rotationFeedforward + rotationFeedback);
//         output.toFieldRelative(currentPose.getRotation());

//         Translation2d translationError =
//                 currentPose.getTranslation().minus(targetState.pose.getTranslation());

//         Logger.recordOutput(logKey + "/CurrentPose", currentPose);
//         Logger.recordOutput(logKey + "/TargetPose", targetState.pose);
//         Logger.recordOutput(logKey + "/XFeedforwardMetersPerSec", xFeedforward);
//         Logger.recordOutput(logKey + "/YFeedforwardMetersPerSec", yFeedforward);
//         Logger.recordOutput(logKey + "/RotationFeedforwardRadPerSec", rotationFeedforward);
//         Logger.recordOutput(logKey + "/XFeedbackMetersPerSec", xFeedback);
//         Logger.recordOutput(logKey + "/YFeedbackMetersPerSec", yFeedback);
//         Logger.recordOutput(logKey + "/RotationFeedbackRadPerSec", rotationFeedback);
//         Logger.recordOutput(logKey + "/TranslationErrorMeters", translationError.getNorm());
//         Logger.recordOutput(
//                 logKey + "/RotationErrorDegrees",
//                 currentPose.getRotation().minus(targetState.pose.getRotation()).getDegrees());
//         Logger.recordOutput(logKey + "/OutputSpeeds", output);

//         return output;
//     }

//     @Override
//     public boolean isHolonomic() {
//         return true;
//     }
// }

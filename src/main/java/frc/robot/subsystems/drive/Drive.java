// Copyright 2021-2025 FRC 6328
// http://github.com/Mechanical-Advantage
//
// This program is free software; you can redistribute it and/or
// modify it under the terms of the GNU General Public License
// version 3 as published by the Free Software Foundation or
// available in the root directory of this project.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.

package frc.robot.subsystems.drive;

import static org.wpilib.units.Units.*;

import com.ctre.phoenix6.swerve.SwerveRequest;
import com.pathplanner.lib.auto.AutoBuilder;
import com.pathplanner.lib.config.ModuleConfig;
import com.pathplanner.lib.config.PIDConstants;
import com.pathplanner.lib.config.RobotConfig;
import com.pathplanner.lib.util.PathPlannerLogging;
import org.wpilib.hardware.hal.FRCNetComm.tInstances;
import org.wpilib.hardware.hal.FRCNetComm.tResourceType;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.math.linalg.Matrix;
import org.wpilib.math.estimator.SwerveDrivePoseEstimator;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.geometry.Twist2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.math.kinematics.SwerveDriveKinematics;
import org.wpilib.math.kinematics.SwerveModulePosition;
import org.wpilib.math.kinematics.SwerveModuleState;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.numbers.N3;
import org.wpilib.math.system.DCMotor;
import org.wpilib.util.Alert;
import org.wpilib.util.Alert.Level;
import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.driverstation.Alliance;
import org.wpilib.system.Timer;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.InstantCommand;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.command2.sysid.SysIdRoutine;
import frc.robot.RobotContainer;
import frc.robot.subsystems.drive.SwerveConfig.Speed;
import frc.robot.subsystems.vision.Vision;
import frc.utility.PhoenixOdometryThread;
import frc.utility.autos.HolonomicDriveController;
import frc.utility.io.devices.GyroIO;
import frc.utility.io.devices.GyroIOInputsAutoLogged;
import frc.utility.io.swerve.Module;
import frc.utility.io.swerve.ModuleIO;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;

public class Drive extends SubsystemBase implements Vision.VisionConsumer {
    private volatile Speed speed = Speed.NORMAL;

    private boolean m_hasAppliedOperatorPerspective = false;

    private Rotation2d fieldDirection = RobotContainer.getSwerveConfig().getBlueAlliancePerspectiveRotation();
    
    // TunerConstants doesn't include these constants, so they are declared locally
    
    public static final double DRIVE_BASE_RADIUS = Math.max(
            Math.max(
                    Math.hypot(RobotContainer.getSwerveConfig().getFrontLeft().LocationX, RobotContainer.getSwerveConfig().getFrontLeft().LocationY),
                    Math.hypot(RobotContainer.getSwerveConfig().getFrontRight().LocationX, RobotContainer.getSwerveConfig().getFrontRight().LocationY)),
            Math.max(
                    Math.hypot(RobotContainer.getSwerveConfig().getBackLeft().LocationX, RobotContainer.getSwerveConfig().getBackLeft().LocationY),
                    Math.hypot(RobotContainer.getSwerveConfig().getBackRight().LocationX, RobotContainer.getSwerveConfig().getBackRight().LocationY)));

    // PathPlanner config constants
    private static final double ROBOT_MASS_KG = 74.088;
    private static final double ROBOT_MOI = 6.883;
    private static final double WHEEL_COF = 1.2;
    private static final RobotConfig PP_CONFIG = new RobotConfig(
            ROBOT_MASS_KG,
            ROBOT_MOI,
            new ModuleConfig(
                    RobotContainer.getSwerveConfig().getFrontLeft().WheelRadius,
                    SwerveConfig.ATTAINABLE_MAX_SPEED.in(MetersPerSecond),
                    WHEEL_COF,
                    DCMotor.getKrakenX60Foc(1).withReduction(RobotContainer.getSwerveConfig().getFrontLeft().DriveMotorGearRatio),
                    RobotContainer.getSwerveConfig().getFrontLeft().SlipCurrent,
                    1),
            getModuleTranslations());

    // public static final DriveTrainSimulationConfig mapleSimConfig = DriveTrainSimulationConfig.Default()
    //         .withRobotMass(Kilograms.of(ROBOT_MASS_KG))
    //         .withCustomModuleTranslations(getModuleTranslations())
    //         .withGyro(COTS.ofPigeon2())
    //         .withSwerveModule(new SwerveModuleSimulationConfig(
    //                 DCMotor.getKrakenX60(1),
    //                 DCMotor.getFalcon500(1),
    //                 RobotContainer.getSwerveConfig().getFrontLeft().DriveMotorGearRatio,
    //                 RobotContainer.getSwerveConfig().getFrontLeft().SteerMotorGearRatio,
    //                 Volts.of(RobotContainer.getSwerveConfig().getFrontLeft().DriveFrictionVoltage),
    //                 Volts.of(RobotContainer.getSwerveConfig().getFrontLeft().SteerFrictionVoltage),
    //                 Meters.of(RobotContainer.getSwerveConfig().getFrontLeft().WheelRadius),
    //                 KilogramSquareMeters.of(RobotContainer.getSwerveConfig().getFrontLeft().SteerInertia),
    //                 WHEEL_COF));

    public static final Lock odometryLock = new ReentrantLock();
    private final GyroIO gyroIO;
    private final GyroIOInputsAutoLogged gyroInputs = new GyroIOInputsAutoLogged();
    private final Module[] modules = new Module[4]; // FL, FR, BL, BR
    private final SysIdRoutine sysId;
    private final Alert gyroDisconnectedAlert =
            new Alert("Disconnected gyro, using kinematics as fallback.", Level.HIGH);

    private final SwerveDriveKinematics kinematics = new SwerveDriveKinematics(getModuleTranslations());
    private Rotation2d rawGyroRotation = new Rotation2d();
    private final SwerveModulePosition[] lastModulePositions = // For delta tracking
            new SwerveModulePosition[] {
                new SwerveModulePosition(),
                new SwerveModulePosition(),
                new SwerveModulePosition(),
                new SwerveModulePosition()
            };
    private final SwerveDrivePoseEstimator poseEstimator =
            new SwerveDrivePoseEstimator(kinematics, rawGyroRotation, lastModulePositions, new Pose2d());

    // private final Consumer<Pose2d> resetSimulationPoseCallBack;

    private boolean isEnabled;

    public Drive(
            boolean isEnabled,
            GyroIO gyroIO,
            ModuleIO flModuleIO,
            ModuleIO frModuleIO,
            ModuleIO blModuleIO,
            ModuleIO brModuleIO) {
            // Consumer<Pose2d> resetSimulationPoseCallBack) {
        this.isEnabled=isEnabled;
        this.gyroIO = gyroIO;
        // this.resetSimulationPoseCallBack = resetSimulationPoseCallBack;
        modules[0] = new Module(flModuleIO, 0, RobotContainer.getSwerveConfig().getFrontLeft());
        modules[1] = new Module(frModuleIO, 1, RobotContainer.getSwerveConfig().getFrontRight());
        modules[2] = new Module(blModuleIO, 2, RobotContainer.getSwerveConfig().getBackLeft());
        modules[3] = new Module(brModuleIO, 3, RobotContainer.getSwerveConfig().getBackRight());

        // Usage reporting for swerve template
        HAL.report(tResourceType.kResourceType_RobotDrive, tInstances.kRobotDriveSwerve_AdvantageKit);

        // Start odometry thread
        PhoenixOdometryThread.getInstance().start();

        // Configure AutoBuilder for PathPlanner
        AutoBuilder.configure(
                this::getPose,
                this::setPose,
                this::getChassisVelocities,
                this::runVelocity,
                new HolonomicDriveController(
                        new PIDConstants(5.0, 0.0, 0.0),
                        new PIDConstants(5.0, 0.0, 0.0),
                        "PathPlanner/Controller"),
                PP_CONFIG,
                () -> MatchState.getAlliance().orElse(Alliance.BLUE) == Alliance.RED,
                this);
        PathPlannerLogging.setLogActivePathCallback((activePath) -> {
            Logger.recordOutput("Odometry/Trajectory", activePath.toArray(new Pose2d[activePath.size()]));
        });
        PathPlannerLogging.setLogTargetPoseCallback((targetPose) -> {
            Logger.recordOutput("Odometry/TrajectorySetpoint", targetPose);
        });

        // Configure SysId
        sysId = new SysIdRoutine(
                new SysIdRoutine.Config(
                        null, null, null, (state) -> Logger.recordOutput("Drive/SysIdState", state.toString())),
                new SysIdRoutine.Mechanism((voltage) -> runCharacterization(voltage.in(Volts)), null, this));
    }

    public void stopDriveMotors() {
        for (var module : modules) {
            module.stopDriveMotor();
        }
    }

    /**
     * Measures the velocity feedforward constants for the drive motors.
     *
     * <p>This command should only be used in voltage control mode.
     */
    public static Command feedforwardCharacterization(Drive drive) {
        List<Double> velocitySamples = new LinkedList<>();
        List<Double> voltageSamples = new LinkedList<>();
        Timer timer = new Timer();

        return Commands.sequence(
                // Reset data
                Commands.runOnce(() -> {
                    velocitySamples.clear();
                    voltageSamples.clear();
                }),

                // Allow modules to orient
                Commands.run(
                                () -> {
                                    drive.runCharacterization(0.0);
                                },
                                drive)
                        .withTimeout(2.0),

                // Start timer
                Commands.runOnce(timer::restart),

                // Accelerate and gather data
                Commands.run(
                                () -> {
                                    double voltage = timer.get() * 0.1;
                                    drive.runCharacterization(voltage);
                                    velocitySamples.add(drive.getFFCharacterizationVelocity());
                                    voltageSamples.add(voltage);
                                },
                                drive)

                        // When cancelled, calculate and print results
                        .finallyDo(() -> {
                            int n = velocitySamples.size();
                            double sumX = 0.0;
                            double sumY = 0.0;
                            double sumXY = 0.0;
                            double sumX2 = 0.0;
                            for (int i = 0; i < n; i++) {
                                sumX += velocitySamples.get(i);
                                sumY += voltageSamples.get(i);
                                sumXY += velocitySamples.get(i) * voltageSamples.get(i);
                                sumX2 += velocitySamples.get(i) * velocitySamples.get(i);
                            }
                            double kS = (sumY * sumX2 - sumX * sumXY) / (n * sumX2 - sumX * sumX);
                            double kV = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);

                            NumberFormat formatter = new DecimalFormat("#0.00000");
                            System.out.println("********** Drive FF Characterization Results **********");
                            System.out.println("\tkS: " + formatter.format(kS));
                            System.out.println("\tkV: " + formatter.format(kV));
                        }));
    }

    /**
     * Takes the {@link SwerveRequest.ForwardPerspectiveValue#BlueAlliance} perpective direction
     * and treats it as the forward direction for
     * {@link SwerveRequest.ForwardPerspectiveValue#OperatorPerspective}.
     * <p>
     * If the operator is in the Blue Alliance Station, this should be 0 degrees.
     * If the operator is in the Red Alliance Station, this should be 180 degrees.
     * <p>
     * This does not change the robot pose, which is in the
     * {@link SwerveRequest.ForwardPerspectiveValue#BlueAlliance} perspective.
     * As a result, the robot pose may need to be reset using {@link #resetPose}.
     *
     * @param fieldDirection Heading indicating which direction is forward from
     *                       the {@link SwerveRequest.ForwardPerspectiveValue#BlueAlliance} perspective
     */
    private void setOperatorPerspectiveForward(Rotation2d fieldDirection) {
        this.fieldDirection=fieldDirection;
    }

    
    @Override
    public void periodic() {
        odometryLock.lock();

        // Only collect sensor values and drain queues while locked.
        try {
            gyroIO.updateInputs(gyroInputs);

            for (int i = 0; i < modules.length; i++) {
                modules[i].updateInputs();
            }
        } finally {
            odometryLock.unlock();
        }

        // Logging and odometry conversions happen outside the lock.
        Logger.processInputs("Drive/Gyro", gyroInputs);

        for (int i = 0; i < modules.length; i++) {
            modules[i].processInputs();
        }

        /*
        * Periodically try to apply the operator perspective.
        * If we haven't applied the operator perspective before, apply it
        * regardless of DS state. Otherwise, only update while disabled.
        */
        if (!m_hasAppliedOperatorPerspective || RobotState.isDisabled()) {
            MatchState.getAlliance().ifPresent(allianceColor -> {
                setOperatorPerspectiveForward(
                        allianceColor == Alliance.RED
                                ? RobotContainer.getSwerveConfig()
                                        .getRedAlliancePerspectiveRotation()
                                : RobotContainer.getSwerveConfig()
                                        .getBlueAlliancePerspectiveRotation());
                m_hasAppliedOperatorPerspective = true;
            });
        }

        // Log empty setpoint states when disabled
        if (RobotState.isDisabled()) {
            Logger.recordOutput(
                    "SwerveStates/Setpoints",
                    new SwerveModuleState[] {});
            Logger.recordOutput(
                    "SwerveStates/SetpointsOptimized",
                    new SwerveModuleState[] {});
        }

        // Update odometry
        double[] sampleTimestamps = modules[0].getOdometryTimestamps();
        int sampleCount = sampleTimestamps.length;

        for (int i = 0; i < sampleCount; i++) {
            SwerveModulePosition[] modulePositions =
                    new SwerveModulePosition[4];
            SwerveModulePosition[] moduleDeltas =
                    new SwerveModulePosition[4];

            for (int moduleIndex = 0; moduleIndex < 4; moduleIndex++) {
                modulePositions[moduleIndex] =
                        modules[moduleIndex].getOdometryPositions()[i];

                moduleDeltas[moduleIndex] = new SwerveModulePosition(
                        modulePositions[moduleIndex].distanceMeters
                                - lastModulePositions[moduleIndex].distanceMeters,
                        modulePositions[moduleIndex].angle);

                lastModulePositions[moduleIndex] = modulePositions[moduleIndex];
            }

            // Update gyro angle
            if (gyroInputs.connected) {
                rawGyroRotation = gyroInputs.odometryYawPositions[i];
            } else {
                Twist2d twist = kinematics.toTwist2d(moduleDeltas);
                rawGyroRotation =
                        rawGyroRotation.plus(new Rotation2d(twist.dtheta));
            }

            // Apply odometry update
            poseEstimator.updateWithTime(
                    sampleTimestamps[i],
                    rawGyroRotation,
                    modulePositions);
        }

        // Update gyro alert
        gyroDisconnectedAlert.set(!gyroInputs.connected);
    }


    public void seedFieldCentric() {
        setPose(new Pose2d(getPose().getTranslation(), new Rotation2d().plus(fieldDirection)));
    }

    /**
     * Runs the drive at the desired velocity.
     *
     * @param speeds Speeds in meters/sec
     */
    public void runVelocity(ChassisVelocities speeds) {
        // Calculate module setpoints
        speeds = ChassisVelocities.discretize(speeds, 0.02);
        SwerveModuleState[] setpointStates = kinematics.toSwerveModuleStates(speeds);
        SwerveDriveKinematics.desaturateWheelSpeeds(setpointStates, SwerveConfig.ATTAINABLE_MAX_SPEED);

        // Log unoptimized setpoints and setpoint speeds
        Logger.recordOutput("SwerveStates/Setpoints", setpointStates);
        Logger.recordOutput("SwerveChassisVelocities/Setpoints", speeds);

        if (isEnabled) {
            // Send setpoints to modules
            for (int i = 0; i < 4; i++) {
                modules[i].runSetpoint(setpointStates[i]);
            }
        }

        // Log optimized setpoints (runSetpoint mutates each state)
        Logger.recordOutput("SwerveStates/SetpointsOptimized", setpointStates);
    }

    /** Runs the drive in a straight line with the specified drive output. */
    public void runCharacterization(double output) {
        for (int i = 0; i < 4; i++) {
            modules[i].runCharacterization(output);
        }
    }

    /**
     * Stops the drivetrain by running {@link Module#stop()}
     * on all swerve modules.
     */
    public void stopModules() {
        for (var module : modules) {
            module.stop();
        }
    }

    /**
     * Stops the drivetrain by applying a {@link ChassisVelocities}
     * with zeros for dx, dy, and theta.
    */
    public void stop() {
        runVelocity(new ChassisVelocities());
    }

    /**
     * Stops the drive and turns the modules to an X arrangement to resist movement. The modules will return to their
     * normal orientations the next time a nonzero velocity is requested.
     */
    public void stopWithX() {
        Rotation2d[] headings = new Rotation2d[4];
        for (int i = 0; i < 4; i++) {
            headings[i] = getModuleTranslations()[i].getAngle();
        }
        kinematics.resetHeadings(headings);
        stop();
    }

    /** Returns a command to run a quasistatic test in the specified direction. */
    public Command sysIdQuasistatic(SysIdRoutine.Direction direction) {
        return run(() -> runCharacterization(0.0)).withTimeout(1.0).andThen(sysId.quasistatic(direction));
    }

    /** Returns a command to run a dynamic test in the specified direction. */
    public Command sysIdDynamic(SysIdRoutine.Direction direction) {
        return run(() -> runCharacterization(0.0)).withTimeout(1.0).andThen(sysId.dynamic(direction));
    }

    /** Returns the module states (turn angles and drive velocities) for all of the modules. */
    @AutoLogOutput(key = "SwerveStates/Measured")
    private SwerveModuleState[] getModuleStates() {
        SwerveModuleState[] states = new SwerveModuleState[4];
        for (int i = 0; i < 4; i++) {
            states[i] = modules[i].getState();
        }
        return states;
    }

    /** Returns the module positions (turn angles and drive positions) for all of the modules. */
    private SwerveModulePosition[] getModulePositions() {
        SwerveModulePosition[] states = new SwerveModulePosition[4];
        for (int i = 0; i < 4; i++) {
            states[i] = modules[i].getPosition();
        }
        return states;
    }

    /** Returns the measured chassis speeds of the robot. */
    @AutoLogOutput(key = "SwerveChassisVelocities/Measured")
    public ChassisVelocities getChassisVelocities() {
        return kinematics.toChassisVelocities(getModuleStates());
    }

    public Command setSpeed(Speed speed) {
        return new InstantCommand(() -> {
            this.speed = speed;
        });
    }

    public double getTranslationalSpeed() {
        return speed.getTranslationalSpeed();
    }

    public double getAngularSpeed() {
        return speed.getAngularSpeed();
    }

    public RobotConfig getPathPlannerRobotConfig() {
        return PP_CONFIG;
    }

    /** Returns the position of each module in radians. */
    public double[] getWheelRadiusCharacterizationPositions() {
        double[] values = new double[4];
        for (int i = 0; i < 4; i++) {
            values[i] = modules[i].getWheelRadiusCharacterizationPosition();
        }
        return values;
    }

    /** Returns the average velocity of the modules in rotations/sec (Phoenix native units). */
    public double getFFCharacterizationVelocity() {
        double output = 0.0;
        for (int i = 0; i < 4; i++) {
            output += modules[i].getFFCharacterizationVelocity() / 4.0;
        }
        return output;
    }

    /** Returns the current odometry pose. */
    @AutoLogOutput(key = "Odometry/Robot")
    public Pose2d getPose() {
        return poseEstimator.getEstimatedPosition();
    }

    /** Returns the current odometry rotation. */
    public Rotation2d getRotation() {
        return getPose().getRotation();
    }

    /** Resets the current odometry pose. */
    public void setPose(Pose2d pose) {
        // resetSimulationPoseCallBack.accept(pose);
        poseEstimator.resetPosition(rawGyroRotation, getModulePositions(), pose);
    }

    /** Adds a new timestamped vision measurement. */
    @Override
    public void accept(Pose2d visionRobotPoseMeters, double timestampSeconds, Matrix<N3, N1> visionMeasurementStdDevs) {
        poseEstimator.addVisionMeasurement(visionRobotPoseMeters, timestampSeconds, visionMeasurementStdDevs);
    }

    /** Returns the maximum linear speed in meters per sec. */
    public double getMaxLinearSpeedMetersPerSec() {
        return SwerveConfig.ATTAINABLE_MAX_SPEED.in(MetersPerSecond);
    }

    /** Returns the maximum angular speed in radians per sec. */
    public double getMaxAngularSpeedRadPerSec() {
        return getMaxLinearSpeedMetersPerSec() / DRIVE_BASE_RADIUS;
    }

    /** Returns an array of module translations. */
    public static Translation2d[] getModuleTranslations() {
        return new Translation2d[] {
            new Translation2d(RobotContainer.getSwerveConfig().getFrontLeft().LocationX, RobotContainer.getSwerveConfig().getFrontLeft().LocationY),
            new Translation2d(RobotContainer.getSwerveConfig().getFrontRight().LocationX, RobotContainer.getSwerveConfig().getFrontRight().LocationY),
            new Translation2d(RobotContainer.getSwerveConfig().getBackLeft().LocationX, RobotContainer.getSwerveConfig().getBackLeft().LocationY),
            new Translation2d(RobotContainer.getSwerveConfig().getBackRight().LocationX, RobotContainer.getSwerveConfig().getBackRight().LocationY)
        };
    }
}

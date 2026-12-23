package frc.utility.template;

import static org.wpilib.units.Units.*;

import org.littletonrobotics.junction.Logger;

import org.wpilib.math.util.MathUtil;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Voltage;
import org.wpilib.util.Alert;
import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.util.Alert.Level;
import org.wpilib.smartdashboard.SmartDashboard;
import org.wpilib.command2.Command;
import org.wpilib.command2.InstantCommand;
import org.wpilib.command2.SequentialCommandGroup;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.command2.WaitCommand;
import org.wpilib.command2.sysid.SysIdRoutine;
import frc.utility.TelemetryUtils;
import frc.utility.TelemetryUtils.Dashboard;
import frc.utility.TelemetryUtils.TelemetryUpdater;
import frc.utility.io.ArmIO;
import frc.utility.io.ArmIOInputsAutoLogged;
import frc.utility.template.Constants.ArmConstants;


public class ArmTemplate extends SubsystemBase implements Dashboard, TelemetryUpdater {
    private final ArmIO io;
    private final ArmIOInputsAutoLogged inputs = new ArmIOInputsAutoLogged();

    private final double minAngleRad;
    private final double maxAngleRad;
    private final Angle resetAngle;

    private double goalAngleRad = 0.0;

    public boolean controlLoopEnabled = true;

    private final String name;
    private final Alert motorDisconnectedAlert;
    private final Alert tempAlert;

    public ArmTemplate(
            boolean isEnabled,
            ArmConstants constants,
            ArmIO io
    ) {
        this.name = constants.name;
        this.minAngleRad = constants.minAngle.in(Radians);
        this.maxAngleRad = constants.maxAngle.in(Radians);
        this.resetAngle = constants.resetAngle;
        this.io = io;

        motorDisconnectedAlert =
            new Alert(name + " motor disconnected", Level.MEDIUM);
        tempAlert =
            new Alert(name + " motor temperature high", Level.MEDIUM);

        TelemetryUtils.registerDashboard(this);
        TelemetryUtils.registerTelemetry(this);
    }

    @Override
    public void periodic() {
        io.updateInputs(inputs);
        Logger.processInputs(name, inputs);

        motorDisconnectedAlert.set(!inputs.motorConnected);
        tempAlert.set(inputs.tempCelsius > 70.0);

        if (controlLoopEnabled && RobotState.isEnabled()) {
            io.setGoalAngleRad(goalAngleRad);
        }
    }

    @Override
    public void elasticInit() {
        SmartDashboard.putData(name + "/Reset Encoder", resetEncoderCommand());
    }

    @Override
    public void practiceWriters() {}

    @Override
    public void alerts() {}

    @Override
    public void updateTelemetry() {
        Logger.recordOutput(name + "/Goal Angle", Math.toDegrees(goalAngleRad));
        Logger.recordOutput(name + "/Current Angle", Math.toDegrees(inputs.positionRad));
        Logger.recordOutput(name + "/Position Setpoint", Math.toDegrees(inputs.closedLoopReferenceRad));
        Logger.recordOutput(name + "/Velocity Setpoint", inputs.closedLoopReferenceVelocityRadPerSec / (2.0 * Math.PI));
        Logger.recordOutput(name + "/Current Velocity", inputs.velocityRadPerSec / (2.0 * Math.PI));
        Logger.recordOutput(name + "/Applied Voltage", inputs.appliedVolts);
        Logger.recordOutput(name + "/Position Error", Math.toDegrees(inputs.closedLoopErrorRad));
    }

    public void setEnabled(boolean isEnabled) {
        io.setEnabled(isEnabled);
    }

    public Command setTargetPositionCommand(Angle goalAngle) {
        return new InstantCommand(() -> setGoalAngle(goalAngle), this);
    }

    public void setGoalAngle(Angle angle) {
        double clamped = Math.clamp(
            angle.in(Radians),
            minAngleRad,
            maxAngleRad
        );

        goalAngleRad = clamped;
    }

    public ArmIOInputsAutoLogged getInputs() {
        return inputs;
    }

    public Angle getGoalAngle() {
        return Radians.of(goalAngleRad);
    }

    public Angle getPositionSetpoint() {
        return Radians.of(inputs.closedLoopReferenceRad);
    }

    public AngularVelocity getVelocitySetpoint() {
        return RadiansPerSecond.of(inputs.closedLoopReferenceVelocityRadPerSec);
    }

    public Angle getPositionError() {
        return Radians.of(inputs.closedLoopErrorRad);
    }

    public Angle getCurrentAngle() {
        return Radians.of(inputs.positionRad);
    }

    public AngularVelocity getVelocity() {
        return RadiansPerSecond.of(inputs.velocityRadPerSec);
    }

    public Voltage getVoltage() {
        return Volts.of(inputs.appliedVolts);
    }

    public void setVoltage(double voltage) {
        io.setVoltage(voltage);
    }

    public void setVoltage(Voltage voltage) {
        io.setVoltage(voltage);
    }

    public void resetEncoder() {
        io.resetEncoder(resetAngle);
        setGoalAngle(resetAngle);
    }

    public void resetEncoder(Angle resetAngle) {
        io.resetEncoder(resetAngle);
        setGoalAngle(resetAngle);
    }

    public Command resetEncoderCommand() {
        return new InstantCommand(this::resetEncoder).ignoringDisable(true);
    }

    public Command resetEncoderCommand(Angle resetAngle) {
        return new InstantCommand(() -> resetEncoder(resetAngle)).ignoringDisable(true);
    }

    public SysIdRoutine getSysIdRoutine() {
        return new SysIdRoutine(
            new SysIdRoutine.Config(
                null,
                Volts.of(0.5),
                null,
                null
            ),
            new SysIdRoutine.Mechanism(
                this::setVoltage,
                log -> log.motor("motor")
                    .voltage(Volts.of(inputs.appliedVolts))
                    .angularPosition(Radians.of(inputs.positionRad))
                    .angularVelocity(RadiansPerSecond.of(inputs.velocityRadPerSec)),
                this
            )
        );
    }

    public Command getSysIdCommand() {
        return new SequentialCommandGroup( // TODO: disable control loop during sysid
            getSysIdRoutine().quasistatic(SysIdRoutine.Direction.kForward)
                .until(this::isAtUpperLimit),
            new WaitCommand(0.1),
            getSysIdRoutine().quasistatic(SysIdRoutine.Direction.kReverse)
                .until(this::isAtLowerLimit),
            new WaitCommand(0.1),
            getSysIdRoutine().dynamic(SysIdRoutine.Direction.kForward)
                .until(this::isAtUpperLimit),
            new WaitCommand(0.1),
            getSysIdRoutine().dynamic(SysIdRoutine.Direction.kReverse)
                .until(this::isAtLowerLimit)
        );
    }

    public boolean atGoal() {
        return Math.abs(Math.toDegrees(inputs.closedLoopErrorRad)) < 5.0;
    }

    private boolean isAtUpperLimit() {
        return inputs.positionRad >= maxAngleRad - 0.05;
    }

    private boolean isAtLowerLimit() {
        return inputs.positionRad <= minAngleRad + 0.05;
    }

    public Command disableControlLoop() {
        return new InstantCommand(() -> controlLoopEnabled = false, this);
    }

    public Command enableControlLoop() {
        return new InstantCommand(() -> controlLoopEnabled = true, this);
    }
}

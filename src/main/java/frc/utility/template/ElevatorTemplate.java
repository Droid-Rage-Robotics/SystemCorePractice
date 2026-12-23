package frc.utility.template;

import static org.wpilib.units.Units.*;

import org.littletonrobotics.junction.Logger;

import org.wpilib.math.util.MathUtil;
import org.wpilib.units.measure.Distance;
import org.wpilib.units.measure.LinearVelocity;
import org.wpilib.units.measure.Voltage;
import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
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
import frc.utility.io.ElevatorIO;
import frc.utility.io.ElevatorIOInputsAutoLogged;
import frc.utility.template.Constants.ElevatorConstants;

public class ElevatorTemplate extends SubsystemBase implements Dashboard, TelemetryUpdater {
    private final ElevatorIO io;
    private final ElevatorIOInputsAutoLogged inputs = new ElevatorIOInputsAutoLogged();

    private final ElevatorConstants constants;
    private final String name;
    private final SysIdRoutine sysIdRoutine;

    private boolean sysIdActive = false;

    private double goalPositionMeters = 0.0;

    public ElevatorTemplate(
            ElevatorConstants constants,
            ElevatorIO io
    ) {
        this.constants = constants;
        this.name = constants.name;
        this.io = io;

        TelemetryUtils.registerDashboard(this);
        TelemetryUtils.registerTelemetry(this);

        sysIdRoutine = createSysIdRoutine();
    }

    @Override
    public void periodic() {
        io.updateInputs(inputs);
        Logger.processInputs(name, inputs);

        if (!sysIdActive && RobotState.isEnabled()) {
            io.setPositionMeters(goalPositionMeters);
        }
    }

    @Override
    public void elasticInit() {
        SmartDashboard.putData(name + "/Reset Encoder", resetEncoderCommand());
    }

    @Override
    public void updateTelemetry() {
        Logger.recordOutput(name + "/Goal Position", goalPositionMeters);
        Logger.recordOutput(name + "/Current Position", inputs.positionMeters);
        Logger.recordOutput(name + "/Position Setpoint", inputs.closedLoopReferenceMeters);
        Logger.recordOutput(name + "/Velocity Setpoint", inputs.closedLoopReferenceVelocityMetersPerSec);
        Logger.recordOutput(name + "/Current Velocity", inputs.velocityMetersPerSec);
        Logger.recordOutput(name + "/Applied Voltage", mainMotorValue(inputs.motorAppliedVolts));
        Logger.recordOutput(name + "/Position Error", inputs.closedLoopErrorMeters);
    }

    @Override public void practiceWriters() {}
    @Override public void alerts() {}

    public void setEnabled(boolean isEnabled) {
        io.setEnabled(isEnabled);
    }

    public Command setTargetPositionCommand(Distance value) {
        return new InstantCommand(() -> setTargetPosition(value), this);
    }

    public void setTargetPosition(Distance position) {
        double clampedMeters = Math.clamp(
            position.in(Meters),
            constants.minDistance.in(Meters),
            constants.maxDistance.in(Meters)
        );

        goalPositionMeters = clampedMeters;
    }

    public Distance getGoalPosition() {
        return Meters.of(goalPositionMeters);
    }

    public Distance getPosition() {
        return Meters.of(inputs.positionMeters);
    }

    public LinearVelocity getVelocity() {
        return MetersPerSecond.of(inputs.velocityMetersPerSec);
    }

    public Voltage getVoltage() {
        return Volts.of(mainMotorValue(inputs.motorAppliedVolts));
    }

    // Inputs can be empty before the first update or when using default IO.
    private double mainMotorValue(double[] values) {
        int index = inputs.mainMotorIndex;
        return index >= 0 && index < values.length ? values[index] : 0.0;
    }

    public Distance getPositionSetpoint() {
        return Meters.of(inputs.closedLoopReferenceMeters);
    }

    public LinearVelocity getVelocitySetpoint() {
        return MetersPerSecond.of(inputs.closedLoopReferenceVelocityMetersPerSec);
    }

    public Distance getPositionError() {
        return Meters.of(inputs.closedLoopErrorMeters);
    }

    public void setVoltage(Voltage voltage) {
        io.setVoltage(voltage);
    }

    public void setVoltage(double voltage) {
        io.setVoltage(Volts.of(voltage));
    }

    public void resetEncoder() {
        io.resetEncoder(Meters.zero());
        setTargetPosition(Meters.zero());
    }

    public Command resetEncoderCommand() {
        return new InstantCommand(this::resetEncoder)
            .ignoringDisable(true);
    }

    private SysIdRoutine createSysIdRoutine() {
        return new SysIdRoutine(
            new SysIdRoutine.Config(),
            new SysIdRoutine.Mechanism(
                this::setVoltage,
                log -> log.motor("motor")
                    .voltage(getVoltage())
                    .linearPosition(getPosition())
                    .linearVelocity(getVelocity()),
                this
            )
        );
    }

    public Command getSysIdCommand() {
        return new SequentialCommandGroup(
            new InstantCommand(() -> sysIdActive = true, this),
            sysIdRoutine.quasistatic(SysIdRoutine.Direction.kForward),
            new WaitCommand(0.1),
            sysIdRoutine.quasistatic(SysIdRoutine.Direction.kReverse),
            new WaitCommand(0.1),
            sysIdRoutine.dynamic(SysIdRoutine.Direction.kForward),
            new WaitCommand(0.1),
            sysIdRoutine.dynamic(SysIdRoutine.Direction.kReverse),
            new InstantCommand(() -> sysIdActive = false, this)
        );
    }

    public boolean atGoal() {
        return Math.abs(inputs.closedLoopErrorMeters) < 0.03;
    }
}

package frc.utility.template;

import static org.wpilib.units.Units.*;

import org.littletonrobotics.junction.Logger;

import org.wpilib.math.util.MathUtil;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Current;
import org.wpilib.units.measure.Voltage;
import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.command2.Command;
import org.wpilib.command2.InstantCommand;
import org.wpilib.command2.SequentialCommandGroup;
import org.wpilib.command2.WaitCommand;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.command2.sysid.SysIdRoutine;
import frc.utility.TelemetryUtils;
import frc.utility.TelemetryUtils.Dashboard;
import frc.utility.TelemetryUtils.TelemetryUpdater;
import frc.utility.io.FlywheelIO;
import frc.utility.io.FlywheelIOInputsAutoLogged;
import frc.utility.template.Constants.FlywheelConstants;

public class FlywheelTemplate extends SubsystemBase implements Dashboard, TelemetryUpdater {
    private final FlywheelIO io;
    private final FlywheelIOInputsAutoLogged inputs = new FlywheelIOInputsAutoLogged();

    private final double maxSpeedRotationsPerSecond;
    private final double minSpeedRotationsPerSecond;
    private final String name;

    private final SysIdRoutine sysIdRoutine;
    private boolean sysIdActive = false;

    private double targetVelocityRotationsPerSecond = 0.0;

    public FlywheelTemplate(
            FlywheelConstants constants,
            FlywheelIO io
    ) {
        this.maxSpeedRotationsPerSecond = constants.maxVelocity.in(RotationsPerSecond);
        this.minSpeedRotationsPerSecond = constants.minVelocity.in(RotationsPerSecond);
        this.name = constants.name;
        this.io = io;

        TelemetryUtils.registerTelemetry(this);

        sysIdRoutine = createSysIdRoutine();
    }

    @Override
    public void periodic() {
        io.updateInputs(inputs);
        Logger.processInputs(name, inputs);

        if (!sysIdActive && RobotState.isEnabled()) {
            io.setVelocityRotationsPerSecond(targetVelocityRotationsPerSecond);
        }
    }

    @Override
    public void elasticInit() {}

    @Override
    public void updateTelemetry() {
        Logger.recordOutput(name + "/Target Velocity", targetVelocityRotationsPerSecond);
        Logger.recordOutput(name + "/Current Velocity", inputs.velocityRotationsPerSecond);
        Logger.recordOutput(name + "/Applied Voltage", mainMotorValue(inputs.motorAppliedVolts));
        Logger.recordOutput(name + "/Torque Current", mainMotorValue(inputs.motorTorqueCurrentAmps));
        Logger.recordOutput(name + "/Velocity Error", inputs.closedLoopErrorRotationsPerSecond);
    }

    @Override
    public void practiceWriters() {}

    @Override
    public void alerts() {}

    public void setEnabled(boolean isEnabled) {
        io.setEnabled(isEnabled);
    }

    public Command setTargetVelocityCommand(AngularVelocity target) {
        return new InstantCommand(() -> setTargetVelocity(target), this);
    }

    public void setTargetVelocity(AngularVelocity target) {
        double clampedRps = Math.clamp(
            target.in(RotationsPerSecond),
            minSpeedRotationsPerSecond,
            maxSpeedRotationsPerSecond
        );

        targetVelocityRotationsPerSecond = clampedRps;
    }

    public AngularVelocity getTargetVelocity() {
        return RotationsPerSecond.of(targetVelocityRotationsPerSecond);
    }

    public double getTargetVelocityRotationsPerSecond() {
        return targetVelocityRotationsPerSecond;
    }

    public AngularVelocity getVelocityError() {
        return RotationsPerSecond.of(inputs.closedLoopErrorRotationsPerSecond);
    }

    public Angle getCurrentAngle() {
        return Rotations.of(inputs.positionRotations);
    }

    public AngularVelocity getVelocity() {
        return RotationsPerSecond.of(inputs.velocityRotationsPerSecond);
    }

    public Voltage getVoltage() {
        return Volts.of(mainMotorValue(inputs.motorAppliedVolts));
    }

    public Current getCurrent() {
        return Amps.of(mainMotorValue(inputs.motorStatorCurrentAmps));
    }

    // Inputs can be empty before the first update or when using default IO.
    private double mainMotorValue(double[] values) {
        int index = inputs.mainMotorIndex;
        return index >= 0 && index < values.length ? values[index] : 0.0;
    }

    public void setVoltage(Voltage voltage) {
        io.setVoltage(voltage);
    }

    public void setVoltage(double voltage) {
        setVoltage(Volts.of(voltage));
    }

    private SysIdRoutine createSysIdRoutine() {
        return new SysIdRoutine(
            new SysIdRoutine.Config(
                null,
                Volts.of(9),
                Seconds.of(10),
                null
            ),
            new SysIdRoutine.Mechanism(
                this::setVoltage,
                log -> log.motor("motor")
                    .voltage(getVoltage())
                    .angularPosition(getCurrentAngle())
                    .angularVelocity(getVelocity()),
                this
            )
        );
    }

    public Command getSysIdCommand() {
        return new SequentialCommandGroup(
            new InstantCommand(() -> sysIdActive = true, this),
            sysIdRoutine.quasistatic(SysIdRoutine.Direction.kForward),
            new WaitCommand(10),
            sysIdRoutine.quasistatic(SysIdRoutine.Direction.kReverse),
            new WaitCommand(10),
            sysIdRoutine.dynamic(SysIdRoutine.Direction.kForward),
            new WaitCommand(10),
            sysIdRoutine.dynamic(SysIdRoutine.Direction.kReverse),
            new WaitCommand(10),
            new InstantCommand(() -> sysIdActive = false, this)
        );
    }

    public boolean atSetpoint() {
        return Math.abs(inputs.closedLoopErrorRotationsPerSecond) < 5.0;
    }
}

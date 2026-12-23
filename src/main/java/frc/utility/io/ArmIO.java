package frc.utility.io;

import static org.wpilib.units.Units.*;

import org.littletonrobotics.junction.AutoLog;

import org.wpilib.units.measure.*;

public interface ArmIO {
    @AutoLog
    class ArmIOInputs {
        public boolean motorConnected = false;
        public boolean encoderConnected = true;

        public double positionRad = 0.0;
        public double velocityRadPerSec = 0.0;
        public double appliedVolts = 0.0;
        public double statorCurrentAmps = 0.0;
        public double tempCelsius = 0.0;

        public double closedLoopReferenceRad = 0.0;
        public double closedLoopReferenceVelocityRadPerSec = 0.0;
        public double closedLoopErrorRad = 0.0;
    }

    default void updateInputs(ArmIOInputs inputs) {}

    default void setEnabled(boolean isEnabled) {}

    default void setGoalAngle(Angle angle) {}

    default void setGoalAngleRad(double angleRad) {
        setGoalAngle(Radians.of(angleRad));
    }

    default void setVoltage(double volts) {
        setVoltage(Volts.of(volts));
    }

    default void setVoltage(Voltage volts) {}

    default void resetEncoder(Angle angle) {}

    default void stop() {
        setVoltage(Volts.zero());
    }
}

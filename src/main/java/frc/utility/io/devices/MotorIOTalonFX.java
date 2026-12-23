package frc.utility.io.devices;

import static org.wpilib.units.Units.Volts;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.controls.ControlRequest;
import com.ctre.phoenix6.hardware.ParentDevice;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.NeutralModeValue;

import org.wpilib.math.filter.Debouncer;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Current;
import org.wpilib.units.measure.Temperature;
import org.wpilib.units.measure.Voltage;
import frc.utility.devices.motor.MotorConstants;

public class MotorIOTalonFX implements MotorIO {
    private final TalonFX motor;
    private final TalonFXConfiguration config;

    private boolean enabled;

    private final StatusSignal<Angle> position;
    private final StatusSignal<AngularVelocity> velocity;
    private final StatusSignal<Voltage> appliedVolts;
    private final StatusSignal<Current> supplyCurrent;
    private final StatusSignal<Current> statorCurrent;
    private final StatusSignal<Current> torqueCurrent;
    private final StatusSignal<Temperature> temp;
    private final BaseStatusSignal[] statusSignals;

    private final Debouncer connectedDebounce = new Debouncer(0.5);

    public MotorIOTalonFX(MotorConstants constants) {
        this.motor = new TalonFX(constants.deviceId, constants.canBus);
        this.config = constants.getConfig();
        this.enabled = constants.isEnabled;

        motor.getConfigurator().apply(config, 0.25);

        position = motor.getPosition();
        velocity = motor.getVelocity();
        appliedVolts = motor.getMotorVoltage();
        supplyCurrent = motor.getSupplyCurrent();
        statorCurrent = motor.getStatorCurrent();
        torqueCurrent = motor.getTorqueCurrent();
        temp = motor.getDeviceTemp();
        statusSignals = new BaseStatusSignal[] {
            position, velocity, appliedVolts,
            supplyCurrent, statorCurrent, torqueCurrent, temp
        };

        BaseStatusSignal.setUpdateFrequencyForAll(
            50.0,
            position,
            velocity,
            appliedVolts
        );

        BaseStatusSignal.setUpdateFrequencyForAll(
            10.0,
            supplyCurrent,
            statorCurrent,
            torqueCurrent
        );

        BaseStatusSignal.setUpdateFrequencyForAll(
            2.0,
            temp
        );

        ParentDevice.optimizeBusUtilizationForAll(motor);
    }

    @Override
    public void updateInputs(MotorIOInputs inputs) {
        BaseStatusSignal.refreshAll(statusSignals);
        copyInputs(inputs);
    }

    /** Returns the cached signals for a mechanism's constructor-time refresh batch. */
    public BaseStatusSignal[] getStatusSignals() {
        return statusSignals.clone();
    }

    /** Copies cached values after the caller has refreshed this motor's signals. */
    public void copyInputs(MotorIOInputs inputs) {
        inputs.connected = connectedDebounce.calculate(
            position.getStatus().isOK()
                && velocity.getStatus().isOK()
                && appliedVolts.getStatus().isOK()
        );

        inputs.positionRotations = position.getValueAsDouble();
        inputs.velocityRotationsPerSecond = velocity.getValueAsDouble();

        inputs.appliedVolts = appliedVolts.getValueAsDouble();
        inputs.supplyCurrentAmps = supplyCurrent.getValueAsDouble();
        inputs.statorCurrentAmps = statorCurrent.getValueAsDouble();
        inputs.torqueCurrentAmps = torqueCurrent.getValueAsDouble();
        inputs.tempCelsius = temp.getValueAsDouble();
    }

    @Override
    public void setVoltage(double volts) {
        if (enabled) {
            motor.setVoltage(volts);
        }
    }

    @Override
    public void setVoltage(Voltage volts) {
        setVoltage(volts.in(Volts));
    }

    // @Override
    // public void setPower(double percent) {
    //     if (enabled) {
    //         motor.set(percent);
    //     }
    // }

    @Override
    public void setControl(ControlRequest request) {
        if (enabled) {
            motor.setControl(request);
        }
    }

    @Override
    public void stop() {
        motor.setVoltage(0.0);
    }

    @Override
    public void setPosition(double rotations) {
        motor.setPosition(rotations);
    }

    @Override
    public void setPosition(Angle angle) {
        motor.setPosition(angle);
    }

    @Override
    public void setBrakeMode(boolean brake) {
        config.MotorOutput.NeutralMode =
            brake ? NeutralModeValue.Brake : NeutralModeValue.Coast;

        motor.getConfigurator().apply(config, 0.25);
    }

    @Override
    public void setCurrentLimits(double supplyLimit, double statorLimit) {
        config.CurrentLimits.SupplyCurrentLimit = supplyLimit;
        config.CurrentLimits.SupplyCurrentLimitEnable = true;
        config.CurrentLimits.StatorCurrentLimit = statorLimit;
        config.CurrentLimits.StatorCurrentLimitEnable = true;

        motor.getConfigurator().apply(config, 0.25);
    }

    public void applyConfig() {
        motor.getConfigurator().apply(config, 0.25);
    }

    public TalonFXConfiguration getConfig() {
        return config;
    }

    public TalonFX getMotor() {
        return motor;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled && !enabled) {
            stop();
        }
        this.enabled = enabled;
    }
}

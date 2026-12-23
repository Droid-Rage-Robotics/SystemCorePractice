package frc.utility.io;

import static org.wpilib.units.Units.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.controls.Follower;
import com.ctre.phoenix6.controls.MotionMagicVoltage;
import com.ctre.phoenix6.controls.VoltageOut;
import com.ctre.phoenix6.hardware.ParentDevice;
import com.ctre.phoenix6.hardware.TalonFX;

import org.wpilib.units.measure.Distance;
import org.wpilib.units.measure.Voltage;
import frc.utility.devices.motor.MotorConstants;
import frc.utility.io.devices.MotorIO;
import frc.utility.io.devices.MotorIOTalonFX;
import frc.utility.template.Constants.ElevatorConstants;

public class ElevatorIOTalonFX implements ElevatorIO {
    private final MotorIOTalonFX[] motors;
    private final MotorIO.MotorIOInputs[] motorInputs;
    private final BaseStatusSignal[][] refreshGroups;

    private final TalonFX mainMotor;
    private final int mainNum;
    private final double metersPerMotorRotation;

    private final MotionMagicVoltage motionMagicRequest = new MotionMagicVoltage(0.0);
    private final VoltageOut voltageRequest = new VoltageOut(0.0);

    private final StatusSignal<Double> closedLoopReference;
    private final StatusSignal<Double> closedLoopReferenceSlope;
    private final StatusSignal<Double> closedLoopError;

    private final Follower[] followerRequests;

    public ElevatorIOTalonFX(
            boolean isEnabled,
            ElevatorConstants constants,
            MotorConstants... motorConstants
    ) {
        this.mainNum = constants.mainNum;
        this.metersPerMotorRotation = constants.metersPerMotorRotation;

        motors = new MotorIOTalonFX[motorConstants.length];
        motorInputs = new MotorIO.MotorIOInputs[motorConstants.length];

        for (int i = 0; i < motorConstants.length; i++) {
            motorConstants[i].isEnabled = isEnabled;
            motors[i] = new MotorIOTalonFX(motorConstants[i]);
            motorInputs[i] = new MotorIO.MotorIOInputs();
        }

        mainMotor = motors[mainNum].getMotor();

        followerRequests = new Follower[motors.length];

        for (int i = 0; i < motors.length; i++) {
            if (i == mainNum) continue;

            followerRequests[i] = new Follower(
                mainMotor.getDeviceID(),
                motorConstants[i].alignment
            );

            motors[i].setControl(followerRequests[i]);
        }

        var config = motorConstants[mainNum].getConfig();

        config.Feedback.SensorToMechanismRatio = 1.0;

        config.Slot0.kP = constants.kP;
        config.Slot0.kI = constants.kI;
        config.Slot0.kD = constants.kD;
        config.Slot0.kV = constants.kV;
        config.Slot0.kA = constants.kA;
        config.Slot0.kS = constants.kS;
        config.Slot0.kG = constants.kG;

        config.MotionMagic.MotionMagicCruiseVelocity =
            constants.maxVelocity.in(MetersPerSecond) / metersPerMotorRotation;

        config.MotionMagic.MotionMagicAcceleration =
            constants.maxAcceleration.in(MetersPerSecondPerSecond) / metersPerMotorRotation;

        config.MotionMagic.MotionMagicJerk = constants.maxJerk;

        mainMotor.getConfigurator().apply(config, 0.25);

        closedLoopReference = mainMotor.getClosedLoopReference();
        closedLoopReferenceSlope = mainMotor.getClosedLoopReferenceSlope();
        closedLoopError = mainMotor.getClosedLoopError();

        BaseStatusSignal.setUpdateFrequencyForAll(
            50.0,
            closedLoopReference,
            closedLoopReferenceSlope,
            closedLoopError
        );

        ParentDevice.optimizeBusUtilizationForAll(mainMotor);

        // Phoenix refresh batches must contain signals from only one CAN network.
        var signalsByNetwork = new LinkedHashMap<String, List<BaseStatusSignal>>();
        for (int i = 0; i < motors.length; i++) {
            var signals = signalsByNetwork.computeIfAbsent(
                motorConstants[i].canBus.getName(), network -> new ArrayList<>());
            Collections.addAll(signals, motors[i].getStatusSignals());
        }
        var leaderSignals = signalsByNetwork.get(motorConstants[mainNum].canBus.getName());
        leaderSignals.add(closedLoopReference);
        leaderSignals.add(closedLoopReferenceSlope);
        leaderSignals.add(closedLoopError);
        refreshGroups = signalsByNetwork.values().stream()
            .map(signals -> signals.toArray(new BaseStatusSignal[0]))
            .toArray(BaseStatusSignal[][]::new);
    }

    @Override
    public void updateInputs(ElevatorIOInputs inputs) {
        for (var signals : refreshGroups) {
            BaseStatusSignal.refreshAll(signals);
        }

        inputs.mainMotorIndex = mainNum;
        if (inputs.motorIds.length != motors.length) {
            inputs.motorIds = new int[motors.length];
            inputs.motorConnected = new boolean[motors.length];
            inputs.motorAppliedVolts = new double[motors.length];
            inputs.motorStatorCurrentAmps = new double[motors.length];
            inputs.motorSupplyCurrentAmps = new double[motors.length];
            inputs.motorTorqueCurrentAmps = new double[motors.length];
            inputs.motorTempCelsius = new double[motors.length];
        }

        for (int i = 0; i < motors.length; i++) {
            motors[i].copyInputs(motorInputs[i]);
            var measured = motorInputs[i];
            inputs.motorIds[i] = motors[i].getMotor().getDeviceID();
            inputs.motorConnected[i] = measured.connected;
            inputs.motorAppliedVolts[i] = measured.appliedVolts;
            inputs.motorStatorCurrentAmps[i] = measured.statorCurrentAmps;
            inputs.motorSupplyCurrentAmps[i] = measured.supplyCurrentAmps;
            inputs.motorTorqueCurrentAmps[i] = measured.torqueCurrentAmps;
            inputs.motorTempCelsius[i] = measured.tempCelsius;
        }

        var mainMotorInputs = motorInputs[mainNum];

        inputs.positionMeters =
            mainMotorInputs.positionRotations * metersPerMotorRotation;

        inputs.velocityMetersPerSec =
            mainMotorInputs.velocityRotationsPerSecond * metersPerMotorRotation;


        inputs.closedLoopReferenceMeters =
            closedLoopReference.getValueAsDouble() * metersPerMotorRotation;

        inputs.closedLoopReferenceVelocityMetersPerSec =
            closedLoopReferenceSlope.getValueAsDouble() * metersPerMotorRotation;

        inputs.closedLoopErrorMeters =
            closedLoopError.getValueAsDouble() * metersPerMotorRotation;

        inputs.encoderConnected = true;
    }

    @Override
    public void setEnabled(boolean isEnabled) {
        // Change permission on every motor.
        // Disabling also stops each motor through the wrapper.
        for (var motor : motors) {
            motor.setEnabled(isEnabled);
        }

        // Restore follower mode after enabling their wrappers.
        if (isEnabled) {
            for (int i = 0; i < motors.length; i++) {
                if (i == mainNum) continue;

                motors[i].setControl(followerRequests[i]);
            }
        }
    }

    @Override
    public void setPosition(Distance position) {
        setPositionMeters(position.in(Meters));
    }

    @Override
    public void setPositionMeters(double positionMeters) {
        double motorRotations = positionMeters / metersPerMotorRotation;
        motors[mainNum].setControl(motionMagicRequest.withPosition(motorRotations));
    }

    @Override
    public void setVoltage(Voltage voltage) {
        motors[mainNum].setControl(voltageRequest.withOutput(voltage));
    }

    @Override
    public void resetEncoder(Distance position) {
        double motorRotations = position.in(Meters) / metersPerMotorRotation;
        motors[mainNum].setPosition(motorRotations);
    }
}

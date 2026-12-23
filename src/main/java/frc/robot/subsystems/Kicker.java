package frc.robot.subsystems;

import static org.wpilib.units.Units.RotationsPerSecond;

import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.NeutralModeValue;

import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.tunable.ComplexTunable;
import org.wpilib.tunable.TunableTable;
import org.wpilib.tunable.Tunables;

import frc.robot.DroidRageConstants;
import frc.utility.devices.motor.MotorConstants;
import frc.utility.io.FlywheelIOTalonFX;
import frc.utility.template.FlywheelTemplate;
import frc.utility.template.Constants.FlywheelConstants;
import lombok.Getter;

public class Kicker extends FlywheelTemplate implements ComplexTunable{
    public enum KickerValue {
        INTAKE(170), //55
        OUTTAKE(-150),
        STOP(0);
        // HOLD(0);

        @Getter private final AngularVelocity kickerValue;

        private KickerValue(double kickerValue) {
            this.kickerValue = RotationsPerSecond.of(kickerValue);
        }
    } 

    private static final FlywheelConstants constants = new FlywheelConstants()
        .withPID(0.2, 0, 0) //.24
        .withFeedforward(0.038, 0.14, 0.25) //.043254, 0.1229, 0.02026
        .withVelocityLimits(RotationsPerSecond.of(-100), RotationsPerSecond.of(100))
        .withName("Kicker")
        .withMainNum(0);
    
    private static final MotorConstants motor = new MotorConstants() 
        .withDeviceId(18)
        .withCANBus(DroidRageConstants.rioCanBus)
        .withDirection(InvertedValue.Clockwise_Positive)
        .withIdleMode(NeutralModeValue.Coast)
        .withSupplyCurrentLimit(45)
        .withStatorCurrentLimit(50);

    public Kicker(boolean isEnabled) {
        super(constants, new FlywheelIOTalonFX(isEnabled, constants, motor));
    }

    @Override
    public void publishTunable(TunableTable table) {
        table.publishBoolean("IndexerOn", () -> isKickerOn(), null);
    }

    @Override
    public void elasticInit() {
        Tunables.publish("Shooter", this);
    }

    @Override
    public void practiceWriters() {}

     public boolean isKickerOn(){
        return Math.abs(getTargetVelocityRotationsPerSecond()) > 1.0e-9;
    }
}

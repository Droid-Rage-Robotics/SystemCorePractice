package frc.utility;

import org.wpilib.command2.button.CommandPS5Controller;
import org.wpilib.command2.button.CommandXboxController;
import org.wpilib.command2.button.Trigger;

public class UniversalController {
    public enum ControllerType {
        XBOX,
        PS5
    }

    private final ControllerType type;
    private final CommandXboxController xbox;
    private final CommandPS5Controller ps5;

    public UniversalController(int port, ControllerType type) {
        this.type=type;
        
        xbox = type == ControllerType.XBOX
            ? new CommandXboxController(port) : null;

        ps5 = type == ControllerType.PS5
            ? new CommandPS5Controller(port) : null;
    }

    public double getRightX() {
        return switch (type) {
            case XBOX -> xbox.getRightX();
            case PS5 -> ps5.getRightX();
        };
    }

    public double getRightY() {
        return switch (type) {
            case XBOX -> xbox.getRightY();
            case PS5 -> ps5.getRightY();
        };
    }

    public double getLeftX() {
        return switch (type) {
            case XBOX -> xbox.getLeftX();
            case PS5 -> ps5.getLeftX();
        };
    }

    public double getLeftY() {
        return switch (type) {
            case XBOX -> xbox.getLeftY();
            case PS5 -> ps5.getLeftY();
        };
    }

    public Trigger rightTrigger() {
        return switch (type) {
            case XBOX -> xbox.rightTrigger();
            case PS5 -> ps5.R2();
        };
    }

    public Trigger leftTrigger() {
        return switch (type) {
            case XBOX -> xbox.leftTrigger();
            case PS5 -> ps5.L2();
        };
    }

    public Trigger rightStick() {
        return switch (type) {
            case XBOX -> xbox.rightStick();
            case PS5 -> ps5.R3();
        };
    }

    public Trigger leftStick() {
        return switch (type) {
            case XBOX -> xbox.leftStick();
            case PS5 -> ps5.L3();
        };
    }

    public Trigger rightBumper() {
        return switch (type) {
            case XBOX -> xbox.rightBumper();
            case PS5 -> ps5.R1();
        };
    }

    public Trigger leftBumper() {
        return switch (type) {
            case XBOX -> xbox.leftBumper();
            case PS5 -> ps5.L1();
        };
    }


    public Trigger povUp() {
        return switch (type) {
            case XBOX -> xbox.povUp();
            case PS5 -> ps5.povUp();
        };
    }

    public Trigger povDown() {
        return switch (type) {
            case XBOX -> xbox.povDown();
            case PS5 -> ps5.povDown();
        };
    }

    public Trigger povLeft() {
        return switch (type) {
            case XBOX -> xbox.povLeft();
            case PS5 -> ps5.povLeft();
        };
    }

    public Trigger povRight() {
        return switch (type) {
            case XBOX -> xbox.povRight();
            case PS5 -> ps5.povRight();
        };
    }
    
    public Trigger a() {
        return switch (type) {
            case XBOX -> xbox.a();
            case PS5 -> ps5.cross();
        };
    }

    public Trigger b() {
        return switch (type) {
            case XBOX -> xbox.b();
            case PS5 -> ps5.circle();
        };
    }

    public Trigger x() {
        return switch (type) {
            case XBOX -> xbox.x();
            case PS5 -> ps5.square();
        };
    }

    public Trigger y() {
        return switch (type) {
            case XBOX -> xbox.y();
            case PS5 -> ps5.triangle();
        };
    }
}

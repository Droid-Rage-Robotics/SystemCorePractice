package frc.robot.commands;

import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.system.Timer;
import org.wpilib.command2.Command;
import frc.robot.DroidRageConstants;
import frc.robot.subsystems.Light;

public class LightCommand extends Command {
    public enum LightState {
        BATTERY_LOW, //Battery Blue
        PAUSE, //Decoration - Blue/Orange

        READY_TO_SCORE, // Score Fuel - Green
        READY_TO_SHOOT, // Hoard Fuel - Green
        NOT_READY, //Not Ready to Shoot - Red

        ALLIANCE_SHIFT, // Orange
        OPPONENT_SHIFT // White
    }

    private Light light;
    private LightState shootState = LightState.PAUSE;
    private Timer intakeTimer = new Timer();
    private Timer elementInTimer = new Timer();
    // private boolean didWeWin = true;

    public LightCommand(Light light) {
        this.light = light;
    }

    @Override
    public void initialize() {
        intakeTimer.start();
        elementInTimer.start();
        if (DroidRageConstants.BatteryLow.get()) {
            shootState = LightState.BATTERY_LOW; //ToDo: Is this different enough from the other light
            light.setAll(light.batteryBlue);
        } else {
            shootState = LightState.PAUSE;
            light.setAlternating(light.DRBlue, light.DROrange); //To Test
        }

    }

    @Override
    public void execute() {
        shootLights();
        shiftLights();
    }
    
    public void shootLights(){
        switch (shootState) {
            case READY_TO_SCORE: //Score Fuel
                light.setShootHalf(light.green);
                break;
            case READY_TO_SHOOT: //Hoard Fuel
                light.setShootHalf(light.green);
                break;
            case NOT_READY: // Hoard Fuel
                light.setShootHalf(light.red);
                break;
            default:
                break;
        }
    }

    public void shiftLights(){ //TODO: Test
        double matchTime = MatchState.getMatchTime();
        if(DroidRageConstants.didWeWin){
            if (matchTime < 30) {
                light.setShiftHalf(light.orange); // Endgame and Auto Shift
            } else if (matchTime < 55 && matchTime > 30) {
                light.setShiftHalf(light.orange); // Shift 4
            } else if (matchTime < 80 && matchTime > 55) {
                light.setShiftHalf(light.white); // Shift 3
            } else if (matchTime < 105 && matchTime > 80) {
                light.setShiftHalf(light.orange); // Shift 2
            } else if (matchTime < 130 && matchTime > 105) {
                light.setShiftHalf(light.white); // Shift 1
            } else if (matchTime > 130) {
                light.setShiftHalf(light.orange); // Transition Shift
            }
        } else{
            if (matchTime < 30) {
                light.setShiftHalf(light.orange); // Endgame and Auto Shift
            } else if (matchTime < 55 && matchTime > 30) {
                light.setShiftHalf(light.white); // Shift 4
            } else if (matchTime < 80 && matchTime > 55) {
                light.setShiftHalf(light.orange); // Shift 3
            } else if (matchTime < 105 && matchTime > 80) {
                light.setShiftHalf(light.white); // Shift 2
            } else if (matchTime < 130 && matchTime > 105) {
                light.setShiftHalf(light.orange); // Shift 1
            } else if (matchTime > 130) {
                light.setShiftHalf(light.orange); // Transition Shift
            }
        }
    }
    @Override
    public void end(boolean interrupted) {
        shootState = LightState.PAUSE;
    }

    @Override
    public boolean isFinished() {
        return true;
    }

    // public double getMatchTime() {// TODO:test
    //     return MatchState.getMatchTime();
    // }
}

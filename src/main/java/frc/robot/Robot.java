package frc.robot;

import org.littletonrobotics.junction.LoggedRobot;

import com.ctre.phoenix6.SignalLogger;

import org.wpilib.driverstation.MatchState;
import org.wpilib.command2.Command;
import org.wpilib.command2.CommandScheduler;
import frc.utility.TelemetryUtils;

public class Robot extends LoggedRobot {
    private final RobotContainer robotContainer = new RobotContainer();

    private final CommandScheduler commandScheduler = CommandScheduler.getInstance();

    private Command autonomousCommand;
    
    @Override
    public void robotPeriodic() {
        commandScheduler.run();
        TelemetryUtils.onRobotPeriodic();
        robotContainer.periodic();
        MatchState.getAlliance().ifPresent(alliance -> DroidRageConstants.alliance = alliance);
    }

    @Override
    public void disabledStart() {
        robotContainer.getDrive().stopModules();
    }
    
    @Override
    public void disabledPeriodic() {
        TelemetryUtils.onDisabledPeriodic();
    }

    @Override
    public void autonomousStart() {
        commandScheduler.cancelAll();

        autonomousCommand = robotContainer.getAutonomousCommand();

        if (autonomousCommand != null) {
            commandScheduler.schedule(autonomousCommand);
        }
    }

    @Override
    public void autonomousEnd(){
        // switch (MatchState.getGameData()) { // Set didWeWin for Lights
        //     case "R": // Red won Auto
        //         DroidRageConstants.didWeWin = DroidRageConstants.alliance == Alliance.RED;
        //         break;
        //     case "B": // Blue won Auto
        //         DroidRageConstants.didWeWin = DroidRageConstants.alliance == Alliance.BLUE;
        //         break;
        // }
        if (autonomousCommand != null) {
            autonomousCommand.cancel();
        }

        robotContainer.resetSubsystemsAutoExit();

    }

    @Override
    public void teleopStart() {
        if (autonomousCommand != null) {
            autonomousCommand.cancel();
        }
        
        MatchState.getAlliance().ifPresent(alliance -> DroidRageConstants.alliance = alliance);

        /* DO NOT INITIALIZE BUTTON BINDINGS HERE */
    }

    @Override
    public void teleopEnd(){
        SignalLogger.stop();
    }
}

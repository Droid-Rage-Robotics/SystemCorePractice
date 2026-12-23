package frc.robot;

import org.littletonrobotics.junction.LoggedRobot;
import org.littletonrobotics.junction.Logger;
import org.littletonrobotics.junction.networktables.NT4Publisher;

import com.ctre.phoenix6.SignalLogger;
import com.pathplanner.lib.commands.PathfindingCommand;
import com.pathplanner.lib.pathfinding.Pathfinding;

import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.RobotState;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchType;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.command2.Command;
import org.wpilib.command2.CommandScheduler;
import frc.utility.TelemetryUtils;
import frc.utility.TelemetryUtils.MatchValue;

public class Robot extends LoggedRobot {
    private final RobotContainer robotContainer = new RobotContainer();

    private final CommandScheduler commandScheduler = CommandScheduler.getInstance();

    private Command autonomousCommand;

    @Override
    public void robotInit() {
        Pathfinding.setPathfinder(new LocalADStarAK());
        commandScheduler.schedule(PathfindingCommand.warmupCommand());;

        if (RobotState.isFMSAttached()) {
            TelemetryUtils.Config.Match = MatchValue.COMPETITION;
        } else {
            TelemetryUtils.Config.Match = MatchValue.PRACTICE;
        }

        TelemetryUtils.onRobotInit();

        MatchState.getAlliance().ifPresent(alliance -> DroidRageConstants.alliance = alliance);

        Logger.addDataReceiver(new NT4Publisher());
        Logger.start();
    }
    
    @Override
    public void robotPeriodic() {
        commandScheduler.run();
        TelemetryUtils.onRobotPeriodic();
        robotContainer.periodic();
        MatchState.getAlliance().ifPresent(alliance -> DroidRageConstants.alliance = alliance);
    }

    @Override
    public void disabledInit() {
        robotContainer.getDrive().stopModules();
    }
    
    @Override
    public void disabledPeriodic() {
        TelemetryUtils.onDisabledPeriodic();
    }

    @Override
    public void autonomousInit() {
        commandScheduler.cancelAll();

        autonomousCommand = robotContainer.getAutonomousCommand();

        if (autonomousCommand != null) {
            commandScheduler.schedule(autonomousCommand);
        }
    }

    @Override
    public void autonomousExit(){
        switch (MatchState.getGameData()) { // Set didWeWin for Lights
            case "R": // Red won Auto
                DroidRageConstants.didWeWin = DroidRageConstants.alliance == Alliance.RED;
                break;
            case "B": // Blue won Auto
                DroidRageConstants.didWeWin = DroidRageConstants.alliance == Alliance.BLUE;
                break;
        }
        if (autonomousCommand != null) {
            autonomousCommand.cancel();
        }

        robotContainer.resetSubsystemsAutoExit();

    }

    @Override
    public void teleopInit() {
        if (autonomousCommand != null) {
            autonomousCommand.cancel();
        }
        
        MatchState.getAlliance().ifPresent(alliance -> DroidRageConstants.alliance = alliance);

        /* DO NOT INITIALIZE BUTTON BINDINGS HERE */
    }

    @Override
    public void teleopExit(){
        SignalLogger.stop();
    }
}

// package frc.robot.commands;

// import org.wpilib.driverstation.GenericHID.RumbleType;
// import org.wpilib.command2.Command;
// import org.wpilib.command2.button.CommandXboxController;;

// public class RumbleCommand extends Command {
// 	public enum RumbleStates {
// 		INTAKE,
// 		ELEMENT_IN,
// 		NOTHING,
// 		END_GAME,
// 		ELEVATOR,
// 		ALIGN    
// 	}
		
// 	private final CommandXboxController driver;   

// 	public RumbleCommand(CommandXboxController driver) {
// 		this.driver = driver;
// 	}
    
// 	@Override
// 	public void execute() {
// 		driver.setRumble(RumbleType.kLeftRumble, 1.0);
// 		driver.setRumble(RumbleType.kRightRumble, 1.0);
// 	}
	
// 	@Override
// 	public void end(boolean interrupted) {
// 		driver.setRumble(RumbleType.kLeftRumble, 0);
// 		driver.setRumble(RumbleType.kRightRumble, 0);
// 	}
// }
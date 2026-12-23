// package frc.robot.commands;

// import org.wpilib.driverstation.GenericHID.RumbleType;
// import org.wpilib.system.Timer;
// import org.wpilib.command2.Command;
// import org.wpilib.command2.button.CommandXboxController;

// public class OperatorXboxControllerRumble extends Command {
//   private Timer rumbleTimer = new Timer();
//   private double rumbleTime, rumble;
//   private CommandXboxController controller;
//   private RumbleType rumbleType;

//   public OperatorXboxControllerRumble(CommandXboxController controller, RumbleType rumbleType, double time, double rumble) {
//     this.controller = controller;
//     this.rumbleTime = time;
//     this.rumbleType = rumbleType;
//     this.rumble = rumble;
//   }

//   // Called when the command is initially scheduled.
//   @Override
//   public void initialize() {}

//   @Override
//   public void execute() {
//     rumbleTimer.start();
//     controller.getHID().setRumble(rumbleType, rumble);
//   }

//   @Override
//   public boolean isFinished() {
//     return rumbleTimer.hasElapsed(rumbleTime);
//   }

//   // Called once the command ends or is interrupted.
//   @Override
//   public void end(boolean interrupted) {
//     controller.getHID().setRumble(RumbleType.kBothRumble, 0);
//     rumbleTimer.stop();
//     rumbleTimer.reset();
//   }
// }
package frc.robot.subsystems.indexer;

import static org.wpilib.units.Units.*;

import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.command2.Command;
import org.wpilib.command2.ParallelCommandGroup;
import lombok.Getter;

public class Indexer {
    public enum IndexerValue {
        INTAKE(100,30),
        OUTTAKE(-30,-30),
        STOP(0,0),
        HOLD(0,0);

        @Getter private final AngularVelocity top;
        @Getter private final AngularVelocity bottom;


        private IndexerValue(double top, double bottom) {
            this.bottom = RotationsPerSecond.of(bottom);
            this.top = RotationsPerSecond.of(top);

        }
    }
    
    @Getter private final BottomRollers bottomRollers;
    @Getter private final TopRoller topRoller;

    public Indexer(BottomRollers bottomRollers, TopRoller topRoller) {
        this.bottomRollers=bottomRollers;
        this.topRoller=topRoller;
    }

    public boolean isIndexerOn(){
        return Math.abs(bottomRollers.getTargetVelocityRotationsPerSecond()) > 1.0e-9;
    }

    public Command setTargetVelocityCommand(IndexerValue target) {
        return new ParallelCommandGroup(
            bottomRollers.setTargetVelocityCommand(target.bottom),
            topRoller.setTargetVelocityCommand(target.top)
        );
    }

    public void setTargetVelocity(IndexerValue target) {
        bottomRollers.setTargetVelocity(target.bottom);
        topRoller.setTargetVelocity(target.top);
    }
}

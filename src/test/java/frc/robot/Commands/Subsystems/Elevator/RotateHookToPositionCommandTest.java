package frc.robot.Commands.Subsystems.Elevator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj2.command.Subsystem;
import frc.robot.Actors.Subsystems.Elevator.Elevator;
import frc.robot.Constants.ElevatorConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The hook command must keep running until the hook is close to its target, measured in the encoder's units. */
class RotateHookToPositionCommandTest {
    /** A stand-in elevator whose hook angle the test sets directly, in rotations like the real CANcoder. */
    static class FakeElevator implements Elevator {
        double angle;
        final Requirement lift = new Requirement("FakeLift");
        final Requirement hook = new Requirement("FakeHook");

        public double getTemp() { return 0; }
        public void setHooks(double percent) {}
        public void setLift(double percent) {}
        public boolean lowerLimitActive() { return false; }
        public boolean handoffLimitActive() { return false; }
        public boolean topLimitActive() { return false; }
        public void setTargetAngle(double angle) {}
        public boolean climbAfterTopLimitSwitch() { return false; }
        public double getCurrentAngle() { return angle; }
        public double getTargetAngle() { return 0; }
        public void periodic() {}
        public Subsystem liftRequirement() { return lift; }
        public Subsystem hookRequirement() { return hook; }
    }

    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    @Test
    void notFinishedWhileTheHookIsFarFromItsTarget() {
        // Catches a tolerance in the wrong units: 2.0 "degrees" compared against rotations finishes at once.
        FakeElevator elevator = new FakeElevator();
        elevator.angle = 0.0; // safe position
        RotateHookToPositionCommand command = new RotateHookToPositionCommand(elevator, ElevatorConstants.hookDeployedPos[0]);
        assertFalse(command.isFinished(), "the hook is 0.11 rotations (about 40 degrees) away, so the command must keep running");
    }

    @Test
    void finishedWhenTheHookIsWithinTwoDegrees() {
        // Control: the command can finish, so the test above is not just a command that never ends.
        FakeElevator elevator = new FakeElevator();
        elevator.angle = ElevatorConstants.hookDeployedPos[0] + 1.0 / 360.0; // one degree past the target
        RotateHookToPositionCommand command = new RotateHookToPositionCommand(elevator, ElevatorConstants.hookDeployedPos[0]);
        assertTrue(command.isFinished());
    }

    @Test
    void neighbouringHookPositionsAreFurtherApartThanTheTolerance() {
        // Catches a tolerance so wide that the command cannot tell two hook positions apart.
        double gap = ElevatorConstants.hookDeployedPos[2] - ElevatorConstants.hookDeployedPos[1];
        assertTrue(ElevatorConstants.hookToleranceRotations < gap,
            "tolerance " + ElevatorConstants.hookToleranceRotations + " is not smaller than the gap " + gap + " between positions 1 and 2");
    }
}

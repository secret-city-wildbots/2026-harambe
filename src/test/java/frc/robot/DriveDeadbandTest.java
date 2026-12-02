package frc.robot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The swerve request ignores any stick command smaller than its deadband. A deadband as large as the top speed would
 * ignore everything below full stick, so these tests keep it a small fraction of the top speed.
 */
class DriveDeadbandTest {
    private static final double MOST = 0.15; // a deadband over 15% of top speed would make the robot feel dead

    @Test
    void driveDeadbandIsASmallFractionOfTopSpeed() {
        // Catches a deadband set to (or near) the top speed, which stops the robot at anything below full stick.
        assertTrue(RobotContainer.drive.Deadband <= MOST * RobotContainer.MaxSpeed,
            "drive deadband " + RobotContainer.drive.Deadband + " m/s is more than 15% of top speed " + RobotContainer.MaxSpeed);
    }

    @Test
    void rotationDeadbandIsASmallFractionOfTopTurnRate() {
        // Catches the same mistake for turning.
        assertTrue(RobotContainer.drive.RotationalDeadband <= MOST * RobotContainer.MaxAngularRate,
            "rotation deadband " + RobotContainer.drive.RotationalDeadband + " rad/s is more than 15% of top turn rate "
                + RobotContainer.MaxAngularRate);
    }

    @Test
    void slowModeCanStillMove() {
        // Catches a deadband that swallows slow mode: half speed must be above the deadband.
        assertTrue(0.5 * RobotContainer.MaxSpeed > RobotContainer.drive.Deadband,
            "half speed is inside the deadband, so slow mode could never move the robot");
    }
}

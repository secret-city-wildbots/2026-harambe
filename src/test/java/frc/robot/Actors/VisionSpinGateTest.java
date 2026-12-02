package frc.robot.Actors;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.util.Units;
import edu.wpi.first.networktables.NetworkTableInstance;
import frc.robot.Constants.VisionConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Vision must skip camera poses while the robot spins fast, because they blur and lag. */
class VisionSpinGateTest {
    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
        // Pretend to be the Limelights: publish one MegaTag2 pose, seeing one tag 1.5 m away, on every camera.
        double[] botpose = {
            3.0, 2.0, 0.0, 0.0, 0.0, 0.0, // x, y, z, roll, pitch, yaw
            20.0, 1, 0.0, 1.5, 0.5,       // latency (ms), tag count, tag span, average distance, average area
            10, 0.0, 0.0, 0.5, 1.5, 1.5, 0.1 // the tag: id, tx, ty, area, distance to camera, distance to robot, ambiguity
        };
        for (String name : VisionConstants.limelightNames) {
            NetworkTableInstance.getDefault().getTable(name).getEntry("botpose_orb_wpiblue").setDoubleArray(botpose);
        }
    }

    /** A Vision whose robot is turning at the given rate. Robot.java gives Vision the turn rate in rotations per second. */
    private static Vision visionTurningAt(double degreesPerSecond) {
        double rotationsPerSecond = Units.degreesToRotations(degreesPerSecond);
        return new Vision(
            () -> 0.0,
            () -> rotationsPerSecond,
            () -> new Pose2d(8.0, 4.0, Rotation2d.kZero), // mid-field, outside every tag zone
            () -> Rotation2d.kZero);
    }

    @Test
    void aStillRobotUsesTheCameraPose() {
        // Control: with no spin, the fake camera pose gets through, so the tests below really test the spin check.
        assertNotNull(visionTurningAt(0).getBestPose());
    }

    @Test
    void aSlowTurnStillUsesTheCameraPose() {
        // 360 degrees per second (1 rotation per second) is under the 720 deg/s limit.
        assertNotNull(visionTurningAt(360).getBestPose());
    }

    @Test
    void aFastSpinSkipsTheCameraPose() {
        // Catches the units bug: 1080 deg/s is 3 rotations per second, and 3 is not more than 720.
        assertNull(visionTurningAt(1080).getBestPose(),
            "the robot is spinning at 1080 deg/s, over the 720 deg/s limit, so the camera pose should be skipped");
    }
}

package frc.robot.Actors.Subsystems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ctre.phoenix6.Utils;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.VecBuilder;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.generated.TunerConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A Limelight stamps each frame with the FPGA clock. CTRE's drivetrain keeps its pose history on a different clock.
 * A vision measurement must still move the pose estimate.
 */
class VisionTimestampTest {
    private static CommandSwerveDrivetrain drivetrain;

    /** Where the "camera" says the robot is: 2 m from where odometry thinks it is. */
    private static final Pose2d VISION_POSE = new Pose2d(2.0, 0.0, Rotation2d.kZero);

    @BeforeAll
    static void startRobot() {
        HAL.initialize(500, 0);
        // The real drivetrain class, running in simulation (CTRE and maple-sim both support desktop simulation).
        drivetrain = TunerConstants.createDrivetrain();
    }

    @BeforeEach
    void putTheRobotAtTheOrigin() {
        drivetrain.resetPose(Pose2d.kZero);
        // Resetting clears the pose history. Wait for the odometry thread to record some new history to match against.
        int updatesAtReset = drivetrain.getState().SuccessfulDaqs;
        assertTrue(waitUntil(() -> drivetrain.getState().SuccessfulDaqs > updatesAtReset + 10, 2.0),
            "the drivetrain's odometry thread isn't running");
    }

    @Test
    void theTwoClocksReallyAreDifferent() {
        // Shows why this matters: the two clocks can be far apart (on a desktop, by how long the computer has been on).
        double fpga = Timer.getFPGATimestamp();
        double ctre = Utils.getCurrentTimeSeconds();
        System.out.println("FPGA clock: " + fpga + " s, CTRE clock: " + ctre + " s");
        assertTrue(Math.abs(ctre - fpga) > 1.5, "expected the two clocks to differ by more than the 1.5 s pose history");
    }

    @Test
    void aFreshLimelightMeasurementMovesThePose() {
        // Catches passing an FPGA timestamp straight to CTRE: the estimator can't find that time and ignores it.
        double limelightTimestamp = Timer.getFPGATimestamp(); // what LimelightHelpers puts in timestampSeconds
        drivetrain.addVisionMeasurement(VISION_POSE, limelightTimestamp, VecBuilder.fill(0.01, 0.01, 9999999));

        boolean moved = waitUntil(() -> drivetrain.getState().Pose.getX() > 1.0, 2.0);
        assertTrue(moved, "pose stayed at x = " + drivetrain.getState().Pose.getX()
            + " m; the vision measurement at x = 2.0 m was ignored");
    }

    @Test
    void aMeasurementOlderThanThePoseHistoryIsIgnored() {
        // Control: the pose doesn't jump for every measurement, so the test above really detects "used".
        double fiveSecondsAgo = Timer.getFPGATimestamp() - 5.0; // older than the 1.5 s pose history
        drivetrain.addVisionMeasurement(VISION_POSE, fiveSecondsAgo, VecBuilder.fill(0.01, 0.01, 9999999));

        waitUntil(() -> false, 0.3); // give the odometry thread time to run
        assertEquals(0.0, drivetrain.getState().Pose.getX(), 0.05);
    }

    /** Polls a condition, because CTRE updates the pose on its own thread. Returns whether it became true in time. */
    private static boolean waitUntil(java.util.function.BooleanSupplier condition, double timeoutSeconds) {
        long deadline = System.nanoTime() + (long) (timeoutSeconds * 1e9);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return condition.getAsBoolean();
    }
}

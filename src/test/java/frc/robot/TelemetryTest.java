package frc.robot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ctre.phoenix6.SignalLogger;
import com.ctre.phoenix6.swerve.SwerveDrivetrain.SwerveDriveState;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.kinematics.SwerveModulePosition;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import edu.wpi.first.networktables.NetworkTableInstance;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The robot pose must reach the dashboard's field view in the shape WPILib's Field2d uses. */
class TelemetryTest {
    @TempDir
    static Path logDir;

    private static SwerveDriveState stateAt(Pose2d pose) {
        SwerveDriveState state = new SwerveDriveState();
        state.Pose = pose;
        state.Speeds = new ChassisSpeeds();
        state.ModuleStates = new SwerveModuleState[] {
            new SwerveModuleState(), new SwerveModuleState(), new SwerveModuleState(), new SwerveModuleState() };
        state.ModuleTargets = state.ModuleStates;
        state.ModulePositions = new SwerveModulePosition[] {
            new SwerveModulePosition(), new SwerveModulePosition(), new SwerveModulePosition(), new SwerveModulePosition() };
        state.OdometryPeriod = 0.004;
        return state;
    }

    @BeforeAll
    static void sendOnePose() {
        HAL.initialize(500, 0);
        SignalLogger.setPath(logDir.toString()); // keep CTRE's log out of the project folder
        Telemetry telemetry = new Telemetry(5.0);
        // The robot at x = 1 m, y = 2 m, turned to face left (90 degrees).
        telemetry.telemeterize(stateAt(new Pose2d(1.0, 2.0, Rotation2d.fromDegrees(90))));
    }

    @AfterAll
    static void stopLogger() {
        SignalLogger.stop();
    }

    @Test
    void thePoseTableIsAField2d() {
        // Control: this part always worked, so a dashboard knows /Pose is a field.
        assertEquals("Field2d", NetworkTableInstance.getDefault().getTable("Pose").getEntry(".type").getString(""));
    }

    @Test
    void theRobotIsPublishedWhereField2dLooksForIt() {
        // Catches the wrong name: WPILib's Field2d calls its robot object "Robot", not "robotPose".
        double[] robot = NetworkTableInstance.getDefault().getTable("Pose").getEntry("Robot").getDoubleArray(new double[0]);
        assertEquals(3, robot.length, "nothing was published at /Pose/Robot");
    }

    @Test
    void theHeadingIsInDegrees() {
        // Catches radians: Field2d reads [x, y, heading in degrees], so 90 degrees must arrive as 90, not 1.57.
        double[] robot = NetworkTableInstance.getDefault().getTable("Pose").getEntry("Robot").getDoubleArray(new double[0]);
        assertArrayEquals(new double[] { 1.0, 2.0, 90.0 }, robot, 1e-9);
    }
}

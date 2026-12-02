package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pathplanner.lib.config.RobotConfig;
import com.pathplanner.lib.path.PathPlannerPath;
import com.pathplanner.lib.trajectory.PathPlannerTrajectory;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import frc.robot.generated.TunerConstants;
import java.io.File;
import java.io.IOException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * PathPlanner plans paths from its own copy of the robot's numbers (deploy/pathplanner/settings.json). They must
 * match the numbers the drivetrain actually drives with (TunerConstants).
 */
class PathPlannerSettingsTest {
    private static RobotConfig pathPlanner;
    private static JsonNode settings;

    @BeforeAll
    static void load() throws Exception {
        HAL.initialize(500, 0);
        pathPlanner = RobotConfig.fromGUISettings(); // the same call CommandSwerveDrivetrain makes
        settings = new ObjectMapper().readTree(new File("src/main/deploy/pathplanner/settings.json"));
    }

    @Test
    void theGearRatioMatches() throws IOException {
        // Catches PathPlanner modelling a different gear set than the one the drivetrain uses.
        assertEquals(TunerConstants.FrontLeft.DriveMotorGearRatio, settings.get("driveGearing").asDouble(), 0.01,
            "drive gear ratio (motor turns per wheel turn)");
    }

    @Test
    void theTopSpeedIsBelowTheFreeSpeed() {
        // Catches PathPlanner planning paths faster than the drivetrain can possibly drive. SpeedAt12Volts is the
        // wheels' FREE speed (no load). PathPlanner wants the true top speed under load, which is always lower:
        // measure it, or use about 85% of free speed.
        double freeSpeed = TunerConstants.FrontLeft.SpeedAt12Volts;
        double planned = pathPlanner.moduleConfig.maxDriveVelocityMPS;
        assertTrue(planned < freeSpeed,
            "PathPlanner's top speed " + planned + " m/s is not below the free speed " + freeSpeed + " m/s");
    }

    @Test
    void pathPlannerCanAccelerateTheRobot() throws Exception {
        // Catches a top speed and current limit that leave PathPlanner no torque to accelerate with. PathPlanner
        // counts the current the motor draws at the top speed as friction; if that is as big as the current limit,
        // it plans zero acceleration and every auto stands still.
        PathPlannerPath path = PathPlannerPath.fromPathFile("back+shoot"); // the default auto, guchi
        PathPlannerTrajectory trajectory = path.generateTrajectory(new ChassisSpeeds(), new Rotation2d(), pathPlanner);
        double seconds = trajectory.getTotalTimeSeconds();
        assertTrue(Double.isFinite(seconds) && seconds < 10.0,
            "the default auto's path takes " + seconds + " s, so PathPlanner cannot accelerate the robot");
        assertTrue(trajectory.sample(0.5).linearVelocity > 0.1,
            "half a second in, PathPlanner plans " + trajectory.sample(0.5).linearVelocity + " m/s");
    }

    @Test
    void theWheelsAndModulesMatch() {
        // Control: these already matched, so the test can tell a match from a mismatch.
        assertEquals(TunerConstants.FrontLeft.WheelRadius, pathPlanner.moduleConfig.wheelRadiusMeters, 0.001,
            "wheel radius (m)");
        assertEquals(new Translation2d(TunerConstants.FrontLeft.LocationX, TunerConstants.FrontLeft.LocationY)
            .getDistance(pathPlanner.moduleLocations[0]), 0.0, 0.001, "front-left module position (m)");
    }
}

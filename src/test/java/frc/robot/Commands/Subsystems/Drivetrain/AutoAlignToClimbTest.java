package frc.robot.Commands.Subsystems.Drivetrain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.pathplanner.lib.auto.AutoBuilder;
import com.pathplanner.lib.config.PIDConstants;
import com.pathplanner.lib.config.RobotConfig;
import com.pathplanner.lib.controllers.PPHolonomicDriveController;
import com.pathplanner.lib.path.GoalEndState;
import com.pathplanner.lib.path.PathConstraints;
import com.pathplanner.lib.path.PathPlannerPath;
import com.pathplanner.lib.pathfinding.Pathfinder;
import com.pathplanner.lib.pathfinding.Pathfinding;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.Pair;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Subsystem;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** On the red alliance, the climb align must drive to the red climb, not the blue one. */
class AutoAlignToClimbTest {
    /** Which alliance PathPlanner thinks we are on. RobotContainer flips paths when this is red. */
    private static boolean onRed = false;

    /** The last place PathPlanner was asked to drive to. */
    private static Translation2d lastGoal = null;

    /** A stand-in for PathPlanner's pathfinder that only writes down the goal it's given. */
    private static class GoalRecorder implements Pathfinder {
        public boolean isNewPathAvailable() { return false; }
        public PathPlannerPath getCurrentPath(PathConstraints constraints, GoalEndState goalEndState) { return null; }
        public void setStartPosition(Translation2d startPosition) {}
        public void setGoalPosition(Translation2d goalPosition) { lastGoal = goalPosition; }
        public void setDynamicObstacles(List<Pair<Translation2d, Translation2d>> obs, Translation2d currentRobotPos) {}
    }

    @BeforeAll
    static void configurePathPlanner() throws Exception {
        HAL.initialize(500, 0);
        Pathfinding.setPathfinder(new GoalRecorder());
        // Configured the same way as CommandSwerveDrivetrain, except for a robot that stays mid-field.
        AutoBuilder.configure(
            () -> new Pose2d(8.0, 4.0, Rotation2d.kZero),
            pose -> {},
            ChassisSpeeds::new,
            (speeds, feedforwards) -> {},
            new PPHolonomicDriveController(new PIDConstants(10, 0, 0), new PIDConstants(7, 0, 0)),
            RobotConfig.fromGUISettings(),
            () -> onRed,
            new Subsystem() {});
    }

    /** Starts the climb align on the given alliance and returns where its first step drives to. */
    private static Translation2d firstGoalOn(boolean red) {
        onRed = red;
        lastGoal = null;
        Command align = new AutoAlignToClimb();
        align.initialize(); // starts the first step, which picks its goal
        return lastGoal;
    }

    @Test
    void onBlueItDrivesToTheBlueClimb() {
        // Control: the blue target is the pose written in the code.
        Translation2d goal = firstGoalOn(false);
        assertEquals(2.5, goal.getX(), 1e-6);
        assertEquals(3.317, goal.getY(), 1e-6);
    }

    @Test
    void onRedItDrivesToTheRedClimb() {
        // Catches pathfindToPose with a blue pose: it never flips, so a red robot drives across the field.
        // The 2026 field is rotated, not mirrored: red (x, y) is (16.54 - x, 8.07 - y).
        Translation2d goal = firstGoalOn(true);
        assertEquals(16.54 - 2.5, goal.getX(), 1e-6);
        assertEquals(8.07 - 3.317, goal.getY(), 1e-6);
    }
}

package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pathplanner.lib.auto.AutoBuilder;
import com.pathplanner.lib.auto.NamedCommands;
import com.pathplanner.lib.commands.PathPlannerAuto;
import com.pathplanner.lib.config.PIDConstants;
import com.pathplanner.lib.config.RobotConfig;
import com.pathplanner.lib.controllers.PPHolonomicDriveController;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.wpilibj2.command.Subsystem;
import frc.robot.Actors.Subsystems.Indexer.IndexerDummy;
import frc.robot.Actors.Subsystems.Shooter.ShooterDummy;
import frc.robot.Actors.Subsystems.Transfer.TransferDummy;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Autos that name a command must find it registered, and a registered shot must not take over the auto. */
class NamedCommandsTest {
    /** Stands in for the drivetrain, so we can tell its requirement apart from the shooter's. */
    private static final Subsystem DRIVE = new Subsystem() {};

    @BeforeAll
    static void setUp() throws Exception {
        HAL.initialize(500, 0);
        // Configured the same way as CommandSwerveDrivetrain, with a stand-in drive.
        AutoBuilder.configure(
            () -> Pose2d.kZero,
            pose -> {},
            ChassisSpeeds::new,
            (speeds, feedforwards) -> {},
            new PPHolonomicDriveController(new PIDConstants(10, 0, 0), new PIDConstants(7, 0, 0)),
            RobotConfig.fromGUISettings(),
            () -> false,
            DRIVE);
        RobotContainer.registerNamedCommands(new ShooterDummy(), new IndexerDummy(), new TransferDummy());
    }

    @Test
    void theAutoLevelShotNamesAreRegistered() {
        // Catches autos whose shot silently becomes Commands.none(): ZZ-SMR-5 and RT-Bump.
        assertTrue(NamedCommands.hasCommand("AimAndShoot"), "ZZ-SMR-5 uses AimAndShoot");
        assertTrue(NamedCommands.hasCommand("NamedAimAndShoot"), "RT-Bump uses NamedAimAndShoot");
    }

    @Test
    void shootIsLeftForTheTeamToDecide() {
        // "Shoot" is also on seven Intake markers, so registering it would fire shots there too. See the PR.
        assertFalse(NamedCommands.hasCommand("Shoot"));
    }

    @Test
    void aRegisteredShotDoesNotMakeTheAutoOwnTheShooter() {
        // Control: if the auto required the shooter, an AimAndShoot marker in the same auto would cancel the auto.
        // RT-Bump has both. asProxy() keeps the shot's requirements out of the auto.
        PathPlannerAuto rtBump = new PathPlannerAuto("RT-Bump");
        assertEquals(Set.of(DRIVE), rtBump.getRequirements());
    }
}

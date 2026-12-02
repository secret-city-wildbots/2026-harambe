package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import frc.robot.Actors.Subsystems.Elevator.ElevatorDummy;
import frc.robot.Actors.Subsystems.Indexer.IndexerDummy;
import frc.robot.Actors.Subsystems.Intake.IntakeDummy;
import frc.robot.Actors.Subsystems.Shooter.ShooterDummy;
import frc.robot.Actors.Subsystems.Transfer.TransferDummy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every mechanism's periodic() must run exactly once per loop, called by the CommandScheduler. */
class MechanismRegistrationTest {
    /** How many times each mechanism's periodic() ran. */
    private static final Map<String, Integer> calls = new TreeMap<>();

    private static void count(String name) {
        calls.merge(name, 1, Integer::sum);
    }

    @BeforeAll
    static void registerAndRunOneLoop() {
        HAL.initialize(500, 0);
        // The Dummy mechanisms, each with a periodic() that writes down that it ran.
        RobotContainer.registerMechanisms(
            new IntakeDummy() { @Override public void periodic() { count("intake"); } },
            new ShooterDummy() { @Override public void periodic() { count("shooter"); } },
            new TransferDummy() { @Override public void periodic() { count("transfer"); } },
            new IndexerDummy() { @Override public void periodic() { count("indexer"); } },
            new ElevatorDummy() { @Override public void periodic() { count("elevator"); } });
        CommandScheduler.getInstance().run(); // one robot loop
    }

    @AfterAll
    static void unregister() {
        CommandScheduler.getInstance().unregisterAllSubsystems();
    }

    @Test
    void theSchedulerRunsEveryMechanismOncePerLoop() {
        // Catches mechanisms that never register: their periodic() only runs if someone remembers to call it.
        assertEquals(Map.of("elevator", 1, "indexer", 1, "intake", 1, "shooter", 1, "transfer", 1), calls);
    }

    @Test
    void robotPeriodicDoesNotAlsoCallThemByHand() throws IOException {
        // Catches periodic() running twice a loop: once from the scheduler, once from Robot.java.
        String robot = Files.readString(Path.of("src/main/java/frc/robot/Robot.java"));
        Matcher m = Pattern.compile("m_robotContainer\\.\\w+\\.periodic\\(\\)").matcher(robot);
        List<String> handCalls = m.results().map(r -> r.group()).toList();
        assertEquals(List.of(), handCalls);
    }
}

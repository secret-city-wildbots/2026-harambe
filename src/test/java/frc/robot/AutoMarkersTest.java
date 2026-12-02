package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import edu.wpi.first.wpilibj2.command.Commands;
import frc.robot.Actors.Subsystems.Intake.Intake;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every event marker in our paths should do something, and the intake-stop markers should stop the intake. */
class AutoMarkersTest {
    /** A stand-in intake that only remembers whether it was told to run. */
    static class FakeIntake implements Intake {
        boolean running = false;
        public void startIntaking() { running = true; }
        public void startOuttaking() { running = true; }
        public void stop() { running = false; }
        public void startIntakeVoltage(double voltage) { running = true; }
    }

    @BeforeAll
    static void enableRobot() {
        HAL.initialize(500, 0);
        // Commands only run while the robot is enabled.
        DriverStationSim.setEnabled(true);
        DriverStationSim.setAutonomous(true);
        DriverStationSim.notifyNewData();
        DriverStation.refreshData();
    }

    @AfterEach
    void clearScheduler() {
        CommandScheduler.getInstance().cancelAll();
    }

    @Test
    void everyMarkerNameInOurPathsIsBound() throws IOException {
        // Catches markers that silently do nothing, like IntakeRetract and StopIntake.
        Set<String> used = new TreeSet<>();
        ObjectMapper json = new ObjectMapper();
        for (File path : new File("src/main/deploy/pathplanner/paths").listFiles((dir, name) -> name.endsWith(".path"))) {
            for (JsonNode marker : json.readTree(path).path("eventMarkers")) {
                used.add(marker.path("name").asText());
            }
        }

        Set<String> bound = new TreeSet<>();
        Matcher m = Pattern.compile("new EventTrigger\\(\"([^\"]+)\"\\)")
            .matcher(Files.readString(Path.of("src/main/java/frc/robot/RobotContainer.java")));
        while (m.find()) {
            bound.add(m.group(1));
        }

        used.removeAll(bound);
        assertEquals(Set.of(), used, "these marker names are used in paths but bound to nothing in RobotContainer");
    }

    @Test
    void stopIntakeStopsAToggledOnIntake() {
        // Catches a stop that doesn't require the intake: the Intake toggle would keep running and turn it back on.
        FakeIntake intake = new FakeIntake();
        Command intakeOn = Commands.runEnd(intake::startIntaking, intake::stop, intake); // as bound to "Intake"
        CommandScheduler.getInstance().schedule(intakeOn);
        CommandScheduler.getInstance().run();
        assertTrue(intake.running, "control: the Intake command turned the intake on");

        CommandScheduler.getInstance().schedule(RobotContainer.stopIntake(intake));
        CommandScheduler.getInstance().run();
        CommandScheduler.getInstance().run();

        assertFalse(intake.running, "the intake is still running");
        assertFalse(intakeOn.isScheduled(), "the Intake toggle is still scheduled, so the next Intake marker would turn it OFF");
    }
}

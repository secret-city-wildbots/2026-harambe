package frc.robot.Utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.wpi.first.hal.HAL;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The auto checker must know which named commands RobotContainer registers, so the dashboard can arm those autos. */
class RegisteredNamedCommandsTest {
    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    private static Set<String> namesIn(String file, String regex) throws IOException {
        Matcher m = Pattern.compile(regex).matcher(Files.readString(Path.of(file)));
        Set<String> out = new TreeSet<>();
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    @Test
    void bothCheckersKnowWhatRobotContainerRegisters() throws IOException {
        // Catches a checker that refuses autos whose named commands are registered.
        Set<String> real = namesIn("src/main/java/frc/robot/RobotContainer.java",
            "NamedCommands\\.registerCommand\\(\\s*\"([^\"]+)\"");
        assertFalse(real.isEmpty(), "found no NamedCommands.registerCommand calls in RobotContainer");
        assertEquals(real, new TreeSet<>(PathPlannerAnalysis.registeredNamedCommands()));

        String python = Files.readString(Path.of("tools/pathplanner_audit.py"));
        Matcher table = Pattern.compile("REGISTERED_NAMED_COMMANDS = \\{([^}]*)\\}").matcher(python);
        assertTrue(table.find(), "tools/pathplanner_audit.py has no REGISTERED_NAMED_COMMANDS");
        Set<String> py = new TreeSet<>();
        Matcher names = Pattern.compile("\"([^\"]+)\"").matcher(table.group(1));
        while (names.find()) {
            py.add(names.group(1));
        }
        assertEquals(real, py);
    }

    @Test
    void autosWithRegisteredShotsCanBeArmed() {
        // Catches the dashboard refusing ZZ-SMR-5 and RT-Bump after their named commands are registered.
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> autos = (Map<String, Map<String, Object>>) PathPlannerAnalysis.analyse().get("autos");
        assertTrue(Boolean.TRUE.equals(autos.get("ZZ-SMR-5").get("loadable")), "ZZ-SMR-5: " + autos.get("ZZ-SMR-5").get("issues"));
        assertTrue(Boolean.TRUE.equals(autos.get("RT-Bump").get("loadable")), "RT-Bump: " + autos.get("RT-Bump").get("issues"));
        // Control: an auto whose named command is still unregistered is still refused.
        assertFalse(Boolean.TRUE.equals(autos.get("BUMP-Ride-LR").get("loadable")));
    }
}

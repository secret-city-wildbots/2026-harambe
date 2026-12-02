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
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The auto checker keeps its own list of the EventTriggers in RobotContainer, twice: once in Java for the
 * dashboard, once in Python for tools/pathplanner_audit.py. All three lists must agree.
 */
class PathPlannerAnalysisTest {
    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    /** Marker name to schedule kind, read from the real bindings: new EventTrigger("Intake").toggleOnTrue(...) */
    private static Map<String, String> robotContainerTriggers() throws IOException {
        String code = Files.readString(Path.of("src/main/java/frc/robot/RobotContainer.java"));
        Matcher m = Pattern.compile("new EventTrigger\\(\"([^\"]+)\"\\)\\s*\\.(\\w+)\\(").matcher(code);
        Map<String, String> out = new TreeMap<>();
        while (m.find()) {
            out.put(m.group(1), m.group(2));
        }
        return out;
    }

    /** Marker name to schedule kind, read from the Python tool's table: "Intake": dict(kind="toggleOnTrue", ... */
    private static Map<String, String> pythonTriggers() throws IOException {
        String code = Files.readString(Path.of("tools/pathplanner_audit.py"));
        String table = code.substring(code.indexOf("TRIGGERS = {"), code.indexOf("\n}", code.indexOf("TRIGGERS = {")));
        Matcher m = Pattern.compile("\"(\\w+)\":\\s*dict\\(kind=\"(\\w+)\"").matcher(table);
        Map<String, String> out = new TreeMap<>();
        while (m.find()) {
            out.put(m.group(1), m.group(2));
        }
        return out;
    }

    @Test
    void theJavaTableMatchesRobotContainer() throws IOException {
        // Catches a checker that models triggers the robot doesn't have, or misses ones it does.
        Map<String, String> real = robotContainerTriggers();
        assertFalse(real.isEmpty(), "found no EventTriggers in RobotContainer; has the binding style changed?");
        assertEquals(real, PathPlannerAnalysis.triggerKinds());
    }

    @Test
    void thePythonTableMatchesRobotContainer() throws IOException {
        // Same check for tools/pathplanner_audit.py, which has its own copy of the table.
        assertEquals(robotContainerTriggers(), pythonTriggers());
    }

    @Test
    void onlyAutosWithAutoLevelNamedCommandsAreMarkedUnloadable() {
        // Catches the dashboard refusing to arm autos that load fine, like HARAMBE and guchi.
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> autos = (Map<String, Map<String, Object>>) PathPlannerAnalysis.analyse().get("autos");

        assertTrue(Boolean.TRUE.equals(autos.get("HARAMBE").get("loadable")), "HARAMBE: " + autos.get("HARAMBE").get("issues"));
        assertTrue(Boolean.TRUE.equals(autos.get("guchi").get("loadable")), "guchi: " + autos.get("guchi").get("issues"));

        // The only autos still refused are the ones with auto-level named commands (a separate question).
        Set<String> unloadable = new TreeSet<>();
        autos.forEach((name, a) -> {
            if (!Boolean.TRUE.equals(a.get("loadable"))) {
                unloadable.add(name);
            }
        });
        assertEquals(Set.of("BUMP-Ride-LR", "BUMP-Ride-RL", "LT-Plow", "RT-Bump", "RT-Plow", "ZZ-SMR-5"), unloadable);
    }
}

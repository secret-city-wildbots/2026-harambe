package frc.robot.WildBoard.Panels;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Flipping a switch on the dashboard must reach the robot code. */
class OverridesTest {
    private final List<String> changes = new ArrayList<>();

    /** The same switches as Dashboard.java, with a change handler that writes down every change it hears about. */
    private Overrides overrides() {
        return new Overrides(new String[] { "Limelight PowerSaver", "Disable Camera Feeds", "CompMode",
            "Disable Shot Smoothing", "Always Aim at Hub", "Disable Shoot Safeties" }, 2)
            .onChange((id, state) -> changes.add(id + "=" + state));
    }

    @Test
    void turningOnASwitchReachesTheRobot() {
        // Catches comparing Strings with ==: the dashboard sends "0,0,0,1,0,0" and no "1" was ever seen.
        Overrides overrides = overrides();
        overrides.onMsg("0,0,0,1,0,0"); // the dashboard turned on switch 3, "Disable Shot Smoothing"

        assertEquals(List.of("3=true"), changes);
        assertArrayEquals(new boolean[] { false, false, false, true, false, false }, overrides.overrideVals);
    }

    @Test
    void turningASwitchBackOffReachesTheRobot() {
        Overrides overrides = overrides();
        overrides.onMsg("0,0,0,1,0,0");
        overrides.onMsg("0,0,0,0,0,0");

        assertEquals(List.of("3=true", "3=false"), changes);
    }

    @Test
    void compModeWorks() {
        // Control: the CompMode message uses startsWith, not ==, so it always worked.
        Overrides overrides = overrides();
        overrides.onMsg("C1");
        assertTrue(overrides.compMode);
    }
}

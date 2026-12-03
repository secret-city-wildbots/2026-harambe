package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.pathplanner.lib.auto.AutoBuilder;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Auto Chooser must offer every auto in deploy/pathplanner/autos, with the default preselected. */
class AutoChooserTest {
    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    /** What a dashboard sees for a chooser: its options and its active choice, read from NetworkTables. */
    private static String[] published(String key, SendableChooser<String> chooser, String part) {
        SmartDashboard.putData(key, chooser);
        SmartDashboard.updateValues();
        var entry = NetworkTableInstance.getDefault().getEntry("/SmartDashboard/" + key + "/" + part);
        return part.equals("options") ? entry.getStringArray(new String[0]) : new String[] {entry.getString("")};
    }

    @Test
    void everyAutoIsAnOption() {
        // Catches an auto file the chooser leaves out, so a dashboard cannot pick it.
        List<String> files = AutoBuilder.getAllAutoNames();
        SendableChooser<String> chooser = RobotContainer.autoChooser(files, RobotContainer.DEFAULT_AUTO);
        Set<String> offered = new TreeSet<>(Arrays.asList(published("Auto Chooser Test", chooser, "options")));
        assertEquals(new TreeSet<>(files), offered);
    }

    @Test
    void theDefaultIsPreselected() {
        // Catches a chooser that starts on no auto or another one: an untouched dashboard must run the default.
        SendableChooser<String> chooser = RobotContainer.autoChooser(List.of("A", RobotContainer.DEFAULT_AUTO, "B"),
            RobotContainer.DEFAULT_AUTO);
        assertEquals(RobotContainer.DEFAULT_AUTO, published("Default Test", chooser, "active")[0]);
        assertEquals(3, published("Default Test", chooser, "options").length);
    }
}

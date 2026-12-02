package frc.robot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doglog.DogLogOptions;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** DogLog should publish live to NetworkTables at home, and only save to the log file on a competition field. */
class LogOptionsTest {
    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    private static void setFieldConnected(boolean onField) {
        DriverStationSim.setFmsAttached(onField);
        DriverStationSim.notifyNewData();
        DriverStation.refreshData();
    }

    @Test
    void atHomeLogsArePublishedLive() {
        // Control: in the pit or at home, you still see DogLog values live in AdvantageScope or a dashboard.
        setFieldConnected(false);
        DogLogOptions options = Robot.logOptions();
        assertTrue(options.ntPublish().getAsBoolean());
    }

    @Test
    void onAFieldLogsAreNotPublishedLive() {
        // Catches withNtPublish(true): it publishes every logged value over the field network during matches.
        setFieldConnected(true);
        DogLogOptions options = Robot.logOptions();
        assertFalse(options.ntPublish().getAsBoolean(), "DogLog would publish to NetworkTables on the field");
    }

    @Test
    void theLogFileStillGetsEverything() {
        // Not publishing live doesn't mean not logging: the log file still records NetworkTables and the Driver Station.
        DogLogOptions options = Robot.logOptions();
        assertTrue(options.captureNt());
        assertTrue(options.captureDs());
    }
}

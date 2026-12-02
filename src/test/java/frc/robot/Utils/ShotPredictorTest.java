package frc.robot.Utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.AllianceStationID;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The shot target must never crash before the Driver Station reports an alliance, and must follow the alliance. */
class ShotPredictorTest {
    @BeforeEach
    void startHal() {
        HAL.initialize(500, 0);
        DriverStationSim.resetData();
        DriverStation.refreshData();
    }

    private static void setAlliance(AllianceStationID station) {
        DriverStationSim.setAllianceStationId(station);
        DriverStationSim.notifyNewData();
        DriverStation.refreshData();
    }

    @Test
    void noAllianceYetGivesTheBlueHubInsteadOfCrashing() {
        // Catches the start-up crash: reading the alliance before the Driver Station reports one.
        setAlliance(AllianceStationID.Unknown);
        assertEquals(ShotPredictor.BLUE_HUB, ShotPredictor.hubPosition());
    }

    @Test
    void theHubFollowsAnAllianceChange() {
        // Catches a hub fixed at class load that never moves when the alliance changes.
        setAlliance(AllianceStationID.Red1);
        assertEquals(ShotPredictor.RED_HUB, ShotPredictor.hubPosition());
        setAlliance(AllianceStationID.Blue2);
        assertEquals(ShotPredictor.BLUE_HUB, ShotPredictor.hubPosition());
    }

    @Test
    void aStillRobotAimsAtTheHubItself() {
        // Catches the aim point drifting from the hub when the robot is not moving.
        setAlliance(AllianceStationID.Red3);
        Translation2d aim = ShotPredictor.getAdjustedHub(new ChassisSpeeds(), 3.0);
        assertEquals(ShotPredictor.RED_HUB, aim);
    }
}

package frc.robot.Actors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.AllianceStationID;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * In a tag zone, the Limelights are told to use only the tags the robot can see from there. On red, that must
 * work in the red half of the field, which is the blue half turned around.
 */
class VisionZonesTest {
    /** The blue right trench, and the same spot turned around for red: (16.54 - x, 8.07 - y). */
    private static final Pose2d BLUE_RIGHT_TRENCH = new Pose2d(4.6, 0.6, Rotation2d.kZero);
    private static final Pose2d RED_RIGHT_TRENCH = new Pose2d(16.54 - 4.6, 8.07 - 0.6, Rotation2d.k180deg);

    @BeforeAll
    static void startHal() {
        HAL.initialize(500, 0);
    }

    /** Puts the robot at a pose on an alliance, lets Vision pick tags, and returns what it told limelight-right. */
    private static int[] tagsAllowedAt(Pose2d pose, AllianceStationID station) {
        DriverStationSim.setAllianceStationId(station);
        DriverStationSim.notifyNewData();
        DriverStation.refreshData();

        Vision vision = new Vision(() -> 0.0, () -> 0.0, () -> pose, () -> pose.getRotation());
        vision.getPoses(); // sets each Limelight's tag filter before reading it

        double[] ids = NetworkTableInstance.getDefault().getTable("limelight-right")
            .getEntry("fiducial_id_filters_set").getDoubleArray(new double[0]);
        return Arrays.stream(ids).mapToInt(id -> (int) id).sorted().toArray();
    }

    @Test
    void blueInTheBlueTrenchUsesTheBlueTrenchTags() {
        // Control: this always worked.
        assertArrayEquals(new int[] { 17, 28 }, tagsAllowedAt(BLUE_RIGHT_TRENCH, AllianceStationID.Blue1));
    }

    @Test
    void redInTheRedTrenchUsesTheRedTrenchTags() {
        // Catches blue-only zone boxes: the red trench was never recognised, so the filter wasn't applied.
        assertArrayEquals(new int[] { 1, 12 }, tagsAllowedAt(RED_RIGHT_TRENCH, AllianceStationID.Red1));
    }

    @Test
    void redInTheBlueTrenchIsNotToldToLookAcrossTheField() {
        // Catches the worst case: tags 1 and 12 are about 10 m away, in the opposite corner.
        // Outside every zone, Vision allows all 32 tags.
        assertEquals(32, tagsAllowedAt(BLUE_RIGHT_TRENCH, AllianceStationID.Red1).length);
    }
}

package frc.robot.generated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.configs.CurrentLimitsConfigs;
import com.ctre.phoenix6.hardware.TalonFX;
import edu.wpi.first.hal.HAL;
import frc.robot.Actors.Subsystems.CommandSwerveDrivetrain;
import frc.robot.Constants.RobotConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The drive current limit in Constants must be the limit the drive motors actually get. */
class DriveCurrentLimitTest {
    private static CommandSwerveDrivetrain drivetrain;

    @BeforeAll
    static void startRobot() {
        HAL.initialize(500, 0);
        // The real drivetrain, in simulation. CTRE configures the simulated motors just like real ones.
        drivetrain = TunerConstants.createDrivetrain();
    }

    /** Reads back the current limits a motor really has. Tries a few times: the motor answers over (simulated) CAN. */
    private static CurrentLimitsConfigs appliedLimits(TalonFX motor) {
        CurrentLimitsConfigs applied = new CurrentLimitsConfigs();
        StatusCode status = StatusCode.RxTimeout;
        for (int attempt = 0; attempt < 5 && !status.isOK(); attempt++) {
            status = motor.getConfigurator().refresh(applied, 1.0);
        }
        assertEquals(StatusCode.OK, status, "couldn't read the motor's configs");
        return applied;
    }

    @Test
    void everyDriveMotorGetsTheLimitFromConstants() {
        // Catches a limit written in one place and overwritten in another: CTRE replaces the drive motor's
        // stator limit with SlipCurrent, whatever driveInitialConfigs says.
        for (int i = 0; i < 4; i++) {
            CurrentLimitsConfigs applied = appliedLimits(drivetrain.getModule(i).getDriveMotor());
            assertTrue(applied.StatorCurrentLimitEnable, "module " + i + ": stator limit is off");
            assertEquals(RobotConstants.driveCurLim, applied.StatorCurrentLimit, 1e-6,
                "module " + i + ": the drive motor's stator current limit (amps)");
        }
    }

    @Test
    void theSteerMotorsKeepTheirOwnLimit() {
        // Control: the steer limit in steerInitialConfigs is not overwritten, so reading configs back works.
        assertEquals(25.0, appliedLimits(drivetrain.getModule(0).getSteerMotor()).StatorCurrentLimit, 1e-6);
    }
}

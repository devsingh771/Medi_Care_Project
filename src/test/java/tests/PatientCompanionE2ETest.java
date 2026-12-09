package tests;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.LoginPage;
import pages.PatientDashboardPage;

@Epic("MedCare Patient Companion")
@Feature("Recovery Plan & Vitals Sync")
public class PatientCompanionE2ETest extends TestBase {

    @Test(
            groups = {"framework", "smoke", "regression", "ui"},
            description = "Verify approved patient can browse recovery sections and log daily vitals"
    )
    @Severity(SeverityLevel.CRITICAL)
    public void testPatientRecoveryPortalAndVitalsSync() {
        PatientDashboardPage patientPortal = new LoginPage(getPage(), getBaseUrl())
                .navigate()
                .loginAsPatient("priya", "patient123")
                .waitForWelcomeHeading("Welcome back, Priya Sharma!");

        patientPortal
                .openSidebarSection("Diet Plan")
                .openSidebarSection("Exercise Guide")
                .openSidebarSection("Medications")
                .openSidebarSection("Emergency Guide")
                .openSidebarSection("Recovery Hub")
                .logVitals("118/78", "105", "58.2", "Feeling energetic after morning walk");

        Assert.assertTrue(patientPortal.isVitalsSyncedConfirmationVisible(),
                "Vitals logger should confirm 'Vitals saved and synced!'");
    }
}

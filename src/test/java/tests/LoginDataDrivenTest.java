package tests;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.DashboardPage;
import pages.LoginPage;
import pages.PatientDashboardPage;
import utils.DataProviderUtil;

import java.util.HashMap;

@Epic("MedCare Authentication")
@Feature("Data-Driven Login & Role Routing")
public class LoginDataDrivenTest extends TestBase {

    @DataProvider(name = "loginCredentials")
    public Object[][] getLoginCredentials() {
        return DataProviderUtil.getJsonDataToMap("src/test/resources/testdata/loginData.json");
    }

    @Test(
            dataProvider = "loginCredentials",
            groups = {"framework", "smoke", "regression", "ui"},
            description = "Verify role-based login routing and invalid credential handling using JSON test data"
    )
    @Severity(SeverityLevel.BLOCKER)
    public void testLoginScenarios(HashMap<String, String> data) {
        LoginPage loginPage = new LoginPage(getPage(), getBaseUrl()).navigate();
        String username = data.get("usernameOrEmail");
        String password = data.get("password");
        String expectedOutcome = data.get("expectedOutcome");
        String expectedRole = data.get("expectedRole");
        String expectedHeading = data.get("expectedHeading");

        if ("error".equalsIgnoreCase(expectedOutcome)) {
            loginPage.submitCredentials(username, password);
            String alertText = loginPage.getAlertMessage();
            Assert.assertTrue(alertText.contains(expectedHeading),
                    "Expected error alert containing '" + expectedHeading + "' but got: " + alertText);
        } else if ("doctor".equalsIgnoreCase(expectedRole)) {
            DashboardPage dashboard = loginPage.loginAsDoctor(username, password);
            Assert.assertEquals(dashboard.getHeadingText(), expectedHeading,
                    "Doctor login should route to Clinical Dashboard");
        } else if ("patient".equalsIgnoreCase(expectedRole)) {
            PatientDashboardPage patientDashboard = loginPage.loginAsPatient(username, password);
            Assert.assertTrue(patientDashboard.isWelcomeHeadingVisible(expectedHeading),
                    "Patient login should route to Patient Companion welcome view: " + expectedHeading);
        } else {
            Assert.fail("Unexpected test data role: " + expectedRole);
        }
    }

    @Test(
            groups = {"framework", "regression", "ui"},
            description = "Verify doctor can sign out cleanly back to the MedCare login portal"
    )
    @Severity(SeverityLevel.NORMAL)
    public void testDoctorLogoutReturnsToPortal() {
        DashboardPage dashboard = new LoginPage(getPage(), getBaseUrl())
                .navigate()
                .loginAsDoctor("doctor", "doctor123")
                .waitForLoaded();

        LoginPage returnedPortal = dashboard.logout();
        Assert.assertTrue(returnedPortal.isPortalVisible(),
                "Logging out should return to MedCare Portal login screen");
    }
}

package tests;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.CarePlanPage;
import pages.DashboardPage;
import pages.LoginPage;
import utils.DataProviderUtil;

import java.util.Map;

@Epic("MedCare UI Network Mocking")
@Feature("Playwright Route Interception with Local Mock Payloads")
public class NetworkMockingTest extends TestBase {

    @Test(
            groups = {"framework", "smoke", "regression", "mock"},
            description = "Verify Dashboard, Review Queue, and Care Plan views render deterministically using page.route() mock JSON payloads"
    )
    @Severity(SeverityLevel.CRITICAL)
    public void testDashboardAndCarePlanWithMockedApiResponses() {
        Page page = getPage();

        String loginMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockLoginDoctor.json");
        String statsMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockStats.json");
        String casesMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockCases.json");
        String reviewMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockReviewQueue.json");
        String planMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockCarePlan.json");
        String geminiMock = DataProviderUtil.readJsonPayload("src/test/resources/mocks/mockGeminiStatus.json");

        page.route("**/api/auth/login", route -> fulfillJson(route, 200, loginMock));
        page.route("**/api/stats", route -> fulfillJson(route, 200, statsMock));
        page.route("**/api/cases", route -> fulfillJson(route, 200, casesMock));
        page.route("**/api/review", route -> fulfillJson(route, 200, reviewMock));
        page.route("**/api/cases/*/plan", route -> fulfillJson(route, 200, planMock));
        page.route("**/api/gemini-status", route -> fulfillJson(route, 200, geminiMock));

        DashboardPage dashboard = new LoginPage(page, getBaseUrl())
                .navigate()
                .loginAsDoctor("doctor", "doctor123")
                .waitForLoaded();

        Assert.assertTrue(dashboard.isCaseDisplayedForPatient("Ramesh Kumar (Mocked)"),
                "Mocked case for Ramesh Kumar should render in Dashboard table");
        Assert.assertTrue(dashboard.isCaseDisplayedForPatient("Priya Sharma (Mocked)"),
                "Mocked case for Priya Sharma should render in Dashboard table");

        CarePlanPage carePlan = dashboard.openCarePlanForPatient("Ramesh Kumar (Mocked)")
                .waitForLoaded();

        Assert.assertTrue(carePlan.isTextVisibleInPlan("Cardiac + Diabetic Low-Sodium Recovery Plan"),
                "Mocked diet plan title should render on Diet Plan tab");

        carePlan.openTab("Red Flags");
        Assert.assertTrue(carePlan.isTextVisibleInPlan("Crushing chest pain or radiating jaw pain"),
                "Mocked emergency symptom should render on Red Flags tab");
    }

    @Test(
            groups = {"framework", "regression", "mock"},
            description = "Verify login page gracefully handles mocked HTTP 500 server error response"
    )
    @Severity(SeverityLevel.NORMAL)
    public void testLoginErrorHandlingWithMocked500Response() {
        Page page = getPage();
        page.route("**/api/auth/login", route -> fulfillJson(
                route,
                500,
                "{\"detail\": \"Simulated upstream authentication outage\"}"
        ));

        LoginPage loginPage = new LoginPage(page, getBaseUrl())
                .navigate()
                .submitCredentials("doctor", "doctor123");

        String alertMessage = loginPage.getAlertMessage();
        Assert.assertTrue(alertMessage.contains("Simulated upstream authentication outage"),
                "UI should surface mocked API error message, got: " + alertMessage);
    }

    private void fulfillJson(Route route, int status, String jsonBody) {
        route.fulfill(new Route.FulfillOptions()
                .setStatus(status)
                .setContentType("application/json")
                .setHeaders(Map.of(
                        "Access-Control-Allow-Origin", "*",
                        "Access-Control-Allow-Headers", "*",
                        "Access-Control-Allow-Methods", "*"
                ))
                .setBody(jsonBody));
    }
}

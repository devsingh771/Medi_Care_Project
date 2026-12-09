package tests;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.CarePlanPage;
import pages.CaseDetailPage;
import pages.DashboardPage;
import pages.LoginPage;
import pages.NewCasePage;
import pages.ReviewQueuePage;
import utils.DataProviderUtil;

import java.util.HashMap;

@Epic("MedCare Clinical Workflow")
@Feature("Discharge Case Creation, NLP Synthesis & Physician Sign-Off")
public class CarePlanWorkflowE2ETest extends TestBase {

    @DataProvider(name = "caseCreationData")
    public Object[][] getCaseCreationData() {
        return DataProviderUtil.getJsonDataToMap("src/test/resources/testdata/newCaseData.json");
    }

    @Test(
            dataProvider = "caseCreationData",
            groups = {"framework", "regression", "ui"},
            description = "End-to-end data-driven doctor workflow: register patient, upload discharge summary, compile NLP care plan, and approve"
    )
    @Severity(SeverityLevel.CRITICAL)
    public void testCreateCompileAndApproveCarePlan(HashMap<String, String> data) {
        DashboardPage dashboard = new LoginPage(getPage(), getBaseUrl())
                .navigate()
                .loginAsDoctor("doctor", "doctor123")
                .waitForLoaded();

        NewCasePage newCasePage = dashboard.clickNewCase()
                .fillPatientDemographics(
                        data.get("patientName"),
                        data.get("age"),
                        data.get("sex"),
                        data.get("weightKg"),
                        data.get("bloodGroup"),
                        data.get("allergies"),
                        data.get("contact"),
                        data.get("address")
                )
                .selectDischargeTemplateAndUpload(data.get("dischargeTemplate"))
                .runDeterministicNlpCompilation();

        Assert.assertTrue(newCasePage.isCarePlanCompiled(),
                "Care plan compilation banner should appear for scenario: " + data.get("scenarioName"));

        CaseDetailPage caseDetail = newCasePage.openCaseFolder();
        Assert.assertTrue(caseDetail.hasExtractedDiagnosis(data.get("expectedDiagnosis")),
                "Case detail should display extracted diagnosis: " + data.get("expectedDiagnosis"));

        CarePlanPage carePlan = caseDetail.openCarePlan()
                .openTab("Diet Plan")
                .openTab("Medications")
                .approveCarePlan(data.get("approverSignature"));

        Assert.assertTrue(carePlan.isCarePlanApproved(),
                "Care plan should display approved & signed off confirmation banner");
    }

    @Test(
            groups = {"framework", "smoke", "regression", "ui"},
            description = "Verify clinician can navigate from Dashboard to Review Queue and inspect pending flagged cases"
    )
    @Severity(SeverityLevel.NORMAL)
    public void testReviewQueueNavigation() {
        ReviewQueuePage reviewQueue = new LoginPage(getPage(), getBaseUrl())
                .navigate()
                .loginAsDoctor("doctor", "doctor123")
                .openReviewQueue()
                .waitForLoaded();

        Assert.assertTrue(reviewQueue.getCurrentUrl().contains("/review"),
                "URL should navigate to /review");
    }
}

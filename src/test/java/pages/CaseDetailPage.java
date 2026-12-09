package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the Case Detail clinical extraction view ({@code CaseDetail.jsx}).
 */
public class CaseDetailPage extends BasePage {

    private final Locator demographicsHeading;
    private final Locator clinicalFindingsHeading;
    private final Locator viewCarePlanButton;
    private final Locator runExtractionButton;
    private final Locator compileCarePlanButton;
    private final Locator dashboardButton;

    public CaseDetailPage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.demographicsHeading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Demographics"));
        this.clinicalFindingsHeading = page.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Clinical Findings Profile"));
        this.viewCarePlanButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("View Care Plan"));
        this.runExtractionButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Run Extraction"));
        this.compileCarePlanButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Compile Care Plan"));
        this.dashboardButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dashboard"));
    }

    public CaseDetailPage waitForLoaded() {
        demographicsHeading.waitFor();
        return this;
    }

    public boolean hasExtractedDiagnosis(String diagnosisSnippet) {
        waitForLoaded();
        clinicalFindingsHeading.waitFor();
        return page.getByText(diagnosisSnippet).first().isVisible();
    }

    public CaseDetailPage runExtractionIfNeeded() {
        waitForLoaded();
        if (runExtractionButton.isVisible()) {
            runExtractionButton.click();
            clinicalFindingsHeading.waitFor();
        }
        return this;
    }

    public CarePlanPage openCarePlan() {
        waitForLoaded();
        if (compileCarePlanButton.isVisible()) {
            compileCarePlanButton.click();
        } else {
            viewCarePlanButton.click();
        }
        return new CarePlanPage(page, baseUrl);
    }

    public DashboardPage returnToDashboard() {
        dashboardButton.click();
        return new DashboardPage(page, baseUrl);
    }
}

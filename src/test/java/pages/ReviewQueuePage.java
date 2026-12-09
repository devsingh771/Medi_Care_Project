package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the clinician Review Queue page ({@code ReviewQueue.jsx}).
 */
public class ReviewQueuePage extends BasePage {

    private final Locator heading;
    private final Locator auditCarePlanButtons;

    public ReviewQueuePage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Review Queue"));
        this.auditCarePlanButtons = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Audit Care Plan"));
    }

    public ReviewQueuePage waitForLoaded() {
        heading.waitFor();
        return this;
    }

    public boolean isPatientInReviewQueue(String patientName) {
        waitForLoaded();
        return page.getByText(patientName).first().isVisible();
    }

    public CarePlanPage auditFirstPendingCarePlan() {
        waitForLoaded();
        auditCarePlanButtons.first().click();
        return new CarePlanPage(page, baseUrl);
    }
}

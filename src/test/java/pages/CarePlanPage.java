package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the generated Care Plan review and physician sign-off view ({@code CarePlanView.jsx}).
 */
public class CarePlanPage extends BasePage {

    private final Locator approvePlanButton;
    private final Locator approvalDialog;
    private final Locator signatureInput;
    private final Locator signOffPlanButton;
    private final Locator approvedBanner;
    private final Locator dashboardButton;

    public CarePlanPage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.approvePlanButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Approve Plan"));
        this.approvalDialog = page.getByRole(AriaRole.DIALOG);
        this.signatureInput = page.getByPlaceholder("Dr. Anil Sharma, MD — Reg# MCI-12345");
        this.signOffPlanButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign off Plan"));
        this.approvedBanner = page.getByText("Care Plan Approved & Signed Off");
        this.dashboardButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dashboard"));
    }

    public CarePlanPage waitForLoaded() {
        page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Diet Plan")).waitFor();
        return this;
    }

    public CarePlanPage openTab(String tabLabel) {
        waitForLoaded();
        page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName(tabLabel)).click();
        return this;
    }

    public boolean isTextVisibleInPlan(String expectedText) {
        return page.getByText(expectedText).first().isVisible();
    }

    public CarePlanPage approveCarePlan(String physicianSignature) {
        waitForLoaded();
        approvePlanButton.click();
        approvalDialog.waitFor();
        signatureInput.fill(physicianSignature);
        signOffPlanButton.click();
        approvedBanner.waitFor();
        return this;
    }

    public boolean isCarePlanApproved() {
        return approvedBanner.isVisible();
    }

    public DashboardPage returnToDashboard() {
        dashboardButton.click();
        return new DashboardPage(page, baseUrl);
    }
}

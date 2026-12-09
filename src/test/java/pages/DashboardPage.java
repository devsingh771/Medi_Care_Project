package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the MedCare clinician dashboard and shared sidebar navigation ({@code Dashboard.jsx}, {@code Layout.jsx}).
 */
public class DashboardPage extends BasePage {

    private final Locator heading;
    private final Locator newCaseButton;
    private final Locator navDashboardButton;
    private final Locator navNewCaseButton;
    private final Locator navReviewQueueButton;
    private final Locator logoutButton;
    private final Locator casesTable;
    private final Locator tableRows;

    public DashboardPage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Clinical Dashboard"));
        this.newCaseButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("New Case").setExact(true)).first();
        this.navDashboardButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dashboard"));
        this.navNewCaseButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("New Case")).last();
        this.navReviewQueueButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Review Queue"));
        this.logoutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout"));
        this.casesTable = page.getByRole(AriaRole.TABLE);
        this.tableRows = page.getByRole(AriaRole.ROW);
    }

    public DashboardPage waitForLoaded() {
        heading.waitFor();
        return this;
    }

    public String getHeadingText() {
        waitForLoaded();
        return heading.innerText();
    }

    public NewCasePage clickNewCase() {
        waitForLoaded();
        newCaseButton.click();
        return new NewCasePage(page, baseUrl);
    }

    public ReviewQueuePage openReviewQueue() {
        waitForLoaded();
        navReviewQueueButton.click();
        return new ReviewQueuePage(page, baseUrl);
    }

    public boolean isCaseDisplayedForPatient(String patientName) {
        waitForLoaded();
        return casesTable.getByText(patientName).first().isVisible();
    }

    public CarePlanPage openCarePlanForPatient(String patientName) {
        waitForLoaded();
        Locator row = tableRows.filter(new Locator.FilterOptions().setHasText(patientName)).first();
        row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("View")).click();
        return new CarePlanPage(page, baseUrl);
    }

    public String getStatCount(String statLabel) {
        waitForLoaded();
        return page.getByText(statLabel, new Page.GetByTextOptions().setExact(true))
                .locator("..")
                .innerText();
    }

    public LoginPage logout() {
        logoutButton.click();
        return new LoginPage(page, baseUrl);
    }
}

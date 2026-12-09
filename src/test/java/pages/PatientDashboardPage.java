package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the Patient Recovery Companion portal ({@code PatientDashboardView.jsx}).
 */
public class PatientDashboardPage extends BasePage {

    private final Locator bpInput;
    private final Locator glucoseInput;
    private final Locator weightInput;
    private final Locator notesInput;
    private final Locator saveVitalsButton;
    private final Locator vitalsSavedAlert;
    private final Locator logoutButton;

    public PatientDashboardPage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.bpInput = page.getByPlaceholder("120/80");
        this.glucoseInput = page.getByPlaceholder("130");
        this.weightInput = page.getByPlaceholder("72.5");
        this.notesInput = page.getByPlaceholder("Active, mild fatigue...");
        this.saveVitalsButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save & Sync Vitals"));
        this.vitalsSavedAlert = page.getByText("Vitals saved and synced!");
        this.logoutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout"));
    }

    public PatientDashboardPage waitForWelcomeHeading(String expectedHeading) {
        page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(expectedHeading)).waitFor();
        return this;
    }

    public boolean isWelcomeHeadingVisible(String expectedHeading) {
        Locator heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(expectedHeading));
        heading.waitFor();
        return heading.isVisible();
    }

    public PatientDashboardPage openSidebarSection(String sectionName) {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(sectionName).setExact(true)).click();
        return this;
    }

    public PatientDashboardPage logVitals(String bp, String glucose, String weight, String notes) {
        bpInput.fill(bp);
        glucoseInput.fill(glucose);
        weightInput.fill(weight);
        notesInput.fill(notes);
        saveVitalsButton.click();
        vitalsSavedAlert.waitFor();
        return this;
    }

    public boolean isVitalsSyncedConfirmationVisible() {
        return vitalsSavedAlert.isVisible();
    }

    public LoginPage logout() {
        logoutButton.click();
        return new LoginPage(page, baseUrl);
    }
}

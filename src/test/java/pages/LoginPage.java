package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the MedCare authentication portal ({@code Login.jsx}).
 */
public class LoginPage extends BasePage {

    private final Locator signInTab;
    private final Locator createAccountTab;
    private final Locator usernameOrEmailInput;
    private final Locator passwordInput;
    private final Locator signInButton;
    private final Locator regUsernameInput;
    private final Locator regEmailInput;
    private final Locator roleCombobox;
    private final Locator createAccountButton;
    private final Locator alertBanner;
    private final Locator portalHeading;

    public LoginPage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.signInTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Sign In"));
        this.createAccountTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Create Account"));
        this.usernameOrEmailInput = page.getByPlaceholder("e.g. doctor or ramesh");
        this.passwordInput = page.getByPlaceholder("••••••••");
        this.signInButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign In"));
        this.regUsernameInput = page.getByPlaceholder("e.g. johndoe");
        this.regEmailInput = page.getByPlaceholder("johndoe@example.com");
        this.roleCombobox = page.getByRole(AriaRole.COMBOBOX).first();
        this.createAccountButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Create Account"));
        this.alertBanner = page.getByRole(AriaRole.ALERT);
        this.portalHeading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("MedCare Portal"));
    }

    public LoginPage navigate() {
        page.navigate(baseUrl + "/");
        portalHeading.waitFor();
        return this;
    }

    public boolean isPortalVisible() {
        return portalHeading.isVisible();
    }

    public LoginPage openSignInTab() {
        signInTab.click();
        return this;
    }

    public LoginPage openCreateAccountTab() {
        createAccountTab.click();
        return this;
    }

    public LoginPage submitCredentials(String usernameOrEmail, String password) {
        usernameOrEmailInput.fill(usernameOrEmail);
        passwordInput.fill(password);
        signInButton.click();
        return this;
    }

    public DashboardPage loginAsDoctor(String usernameOrEmail, String password) {
        submitCredentials(usernameOrEmail, password);
        return new DashboardPage(page, baseUrl);
    }

    public PatientDashboardPage loginAsPatient(String usernameOrEmail, String password) {
        submitCredentials(usernameOrEmail, password);
        return new PatientDashboardPage(page, baseUrl);
    }

    public LoginPage registerDoctor(String username, String email, String password) {
        openCreateAccountTab();
        regUsernameInput.fill(username);
        regEmailInput.fill(email);
        passwordInput.fill(password);
        selectMuiOption(roleCombobox, "Doctor / Clinician");
        createAccountButton.click();
        return this;
    }

    public String getAlertMessage() {
        alertBanner.waitFor();
        return alertBanner.innerText();
    }
}

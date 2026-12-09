package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Page Object for the 3-step New Discharge Case wizard ({@code NewCase.jsx}).
 */
public class NewCasePage extends BasePage {

    private final Locator heading;
    private final Locator fullNameInput;
    private final Locator ageInput;
    private final Locator sexCombobox;
    private final Locator weightInput;
    private final Locator bloodGroupCombobox;
    private final Locator allergiesInput;
    private final Locator contactInput;
    private final Locator addressInput;
    private final Locator continueToDocumentButton;

    private final Locator dischargeSummaryTextarea;
    private final Locator uploadAndContinueButton;

    private final Locator deterministicNlpCard;
    private final Locator runCompileButton;
    private final Locator compileSuccessBanner;
    private final Locator openCaseFolderButton;

    public NewCasePage(Page page, String baseUrl) {
        super(page, baseUrl);
        this.heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("New Discharge Case"));
        this.fullNameInput = page.getByPlaceholder("Ramesh Kumar");
        this.ageInput = page.getByPlaceholder("65");
        this.sexCombobox = page.getByRole(AriaRole.COMBOBOX).first();
        this.weightInput = page.getByPlaceholder("70.0");
        this.bloodGroupCombobox = page.getByRole(AriaRole.COMBOBOX).nth(1);
        this.allergiesInput = page.getByPlaceholder("e.g. penicillin, sulfonamide (comma separated)");
        this.contactInput = page.getByPlaceholder("10-digit mobile number");
        this.addressInput = page.getByPlaceholder("City, State");
        this.continueToDocumentButton = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Continue to Document Upload"));

        this.dischargeSummaryTextarea = page.getByPlaceholder("Paste medical text here...");
        this.uploadAndContinueButton = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Upload & Continue"));

        this.deterministicNlpCard = page.getByText("Deterministic NLP");
        this.runCompileButton = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Run Extraction & Rule Compile"));
        this.compileSuccessBanner = page.getByText("Care Plan Compiled Successfully!");
        this.openCaseFolderButton = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Open Case Folder"));
    }

    public NewCasePage waitForLoaded() {
        heading.waitFor();
        return this;
    }

    public NewCasePage fillPatientDemographics(
            String name,
            String age,
            String sex,
            String weightKg,
            String bloodGroup,
            String allergies,
            String contact,
            String address) {
        waitForLoaded();
        fullNameInput.fill(name);
        ageInput.fill(age);
        if (sex != null && !sex.isBlank()) {
            selectMuiOption(sexCombobox, sex);
        }
        if (weightKg != null && !weightKg.isBlank()) {
            weightInput.fill(weightKg);
        }
        if (bloodGroup != null && !bloodGroup.isBlank()) {
            selectMuiOption(bloodGroupCombobox, bloodGroup);
        }
        if (allergies != null && !allergies.isBlank()) {
            allergiesInput.fill(allergies);
        }
        if (contact != null && !contact.isBlank()) {
            contactInput.fill(contact);
        }
        if (address != null && !address.isBlank()) {
            addressInput.fill(address);
        }
        continueToDocumentButton.click();
        dischargeSummaryTextarea.waitFor();
        return this;
    }

    public NewCasePage selectDischargeTemplateAndUpload(String templateButtonPrefix) {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(templateButtonPrefix)).click();
        uploadAndContinueButton.click();
        deterministicNlpCard.waitFor();
        return this;
    }

    public NewCasePage runDeterministicNlpCompilation() {
        deterministicNlpCard.click();
        runCompileButton.click();
        compileSuccessBanner.waitFor();
        return this;
    }

    public boolean isCarePlanCompiled() {
        return compileSuccessBanner.isVisible();
    }

    public CaseDetailPage openCaseFolder() {
        openCaseFolderButton.click();
        return new CaseDetailPage(page, baseUrl);
    }
}

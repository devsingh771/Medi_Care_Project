package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Base Page Object providing shared Playwright page reference and MUI helper interactions.
 */
public abstract class BasePage {

    protected final Page page;
    protected final String baseUrl;

    protected BasePage(Page page, String baseUrl) {
        this.page = page;
        this.baseUrl = baseUrl;
    }

    protected void selectMuiOption(Locator combobox, String optionText) {
        combobox.click();
        page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(optionText).setExact(true)).click();
    }

    public String getCurrentUrl() {
        return page.url();
    }
}

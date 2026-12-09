package tests;

import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import io.qameta.allure.Allure;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import utils.ConfigReader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Thread-safe Playwright lifecycle base class supporting parallel TestNG execution,
 * Maven CLI overrides ({@code -Dbrowser}, {@code -Denv}, {@code -Dheadless}), and Allure failure artifacts.
 */
public abstract class TestBase {

    private static final ThreadLocal<Playwright> PLAYWRIGHT_TL = new ThreadLocal<>();
    private static final ThreadLocal<Browser> BROWSER_TL = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> CONTEXT_TL = new ThreadLocal<>();
    private static final ThreadLocal<Page> PAGE_TL = new ThreadLocal<>();
    private static final ThreadLocal<String> BASE_URL_TL = new ThreadLocal<>();
    private static final ThreadLocal<String> API_URL_TL = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        String browserName = ConfigReader.getBrowser();
        String env = ConfigReader.getEnvironment();
        boolean headless = ConfigReader.isHeadless();
        double slowMoMs = ConfigReader.getSlowMoMs();
        double timeoutMs = ConfigReader.getDefaultTimeoutMs();

        BASE_URL_TL.set(ConfigReader.getBaseUrl(env));
        API_URL_TL.set(ConfigReader.getApiUrl(env));

        Playwright playwright = Playwright.create();
        PLAYWRIGHT_TL.set(playwright);

        Browser browser = launchBrowser(playwright, browserName, headless, slowMoMs);
        BROWSER_TL.set(browser);

        BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1440, 900));
        context.setDefaultTimeout(timeoutMs);
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(false));
        CONTEXT_TL.set(context);

        Page page = context.newPage();
        page.setDefaultTimeout(timeoutMs);
        PAGE_TL.set(page);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        BrowserContext context = CONTEXT_TL.get();
        Page page = PAGE_TL.get();

        try {
            if (result != null && result.getStatus() == ITestResult.FAILURE) {
                attachFailureArtifacts(result, context, page);
            } else if (context != null) {
                context.tracing().stop();
            }
        } finally {
            closeQuietly(context);
            closeQuietly(BROWSER_TL.get());
            closeQuietly(PLAYWRIGHT_TL.get());

            PAGE_TL.remove();
            CONTEXT_TL.remove();
            BROWSER_TL.remove();
            PLAYWRIGHT_TL.remove();
            BASE_URL_TL.remove();
            API_URL_TL.remove();
        }
    }

    private Browser launchBrowser(Playwright playwright, String browserName, boolean headless, double slowMoMs) {
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
                .setHeadless(headless)
                .setSlowMo(slowMoMs);
        return switch (browserName) {
            case "chrome", "chromium" -> playwright.chromium().launch(options);
            case "firefox" -> playwright.firefox().launch(options);
            case "safari", "webkit" -> playwright.webkit().launch(options);
            default -> throw new IllegalArgumentException(
                    "Unsupported browser '" + browserName + "'. Supported values: chrome, firefox, safari.");
        };
    }

    private void attachFailureArtifacts(ITestResult result, BrowserContext context, Page page) {
        String testName = result.getMethod().getMethodName();
        if (page != null && !page.isClosed()) {
            try {
                byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
                Allure.addAttachment(testName + " - Failure Screenshot", "image/png",
                        new ByteArrayInputStream(screenshot), ".png");
            } catch (Exception ignored) {
                // Best-effort artifact capture; do not mask the original test failure.
            }
        }

        if (context != null) {
            Path tracePath = null;
            try {
                Path traceDir = Path.of("target", "allure-results", "traces");
                Files.createDirectories(traceDir);
                tracePath = traceDir.resolve(testName + "-" + Thread.currentThread().getId() + ".zip");
                context.tracing().stop(new Tracing.StopOptions().setPath(tracePath));
                byte[] traceBytes = Files.readAllBytes(tracePath);
                Allure.addAttachment(testName + " - Playwright Trace", "application/zip",
                        new ByteArrayInputStream(traceBytes), ".zip");
            } catch (IOException | RuntimeException ignored) {
                // Best-effort trace attachment.
            }
        }
    }

    private void closeQuietly(AutoCloseable resource) {
        if (resource != null) {
            try {
                resource.close();
            } catch (Exception ignored) {
                // Ignore cleanup exceptions during teardown.
            }
        }
    }

    protected Playwright getPlaywright() {
        return PLAYWRIGHT_TL.get();
    }

    protected Browser getBrowser() {
        return BROWSER_TL.get();
    }

    protected BrowserContext getContext() {
        return CONTEXT_TL.get();
    }

    protected Page getPage() {
        return PAGE_TL.get();
    }

    protected String getBaseUrl() {
        return BASE_URL_TL.get();
    }

    protected String getApiUrl() {
        return API_URL_TL.get();
    }

    /**
     * Creates an {@link APIRequestContext} configured for the active environment's API base URL.
     */
    protected APIRequestContext createApiContext() {
        return getPlaywright().request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL(getApiUrl())
                .setExtraHTTPHeaders(Map.of("Content-Type", "application/json")));
    }

    /**
     * Creates an authenticated {@link APIRequestContext} carrying a Bearer JWT token.
     */
    protected APIRequestContext createAuthenticatedApiContext(String bearerToken) {
        return getPlaywright().request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL(getApiUrl())
                .setExtraHTTPHeaders(Map.of(
                        "Content-Type", "application/json",
                        "Authorization", "Bearer " + bearerToken
                )));
    }
}

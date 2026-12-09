package tests;

import com.google.gson.Gson;
import com.jayway.jsonpath.JsonPath;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import utils.DataProviderUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Epic("MedCare API Automation")
@Feature("JWT Authentication & User CRUD Lifecycle")
public class AuthAndUserCrudApiTest extends TestBase {

    private static final Gson GSON = new Gson();

    @DataProvider(name = "apiUserCrudData")
    public Object[][] getApiUserCrudData() {
        return DataProviderUtil.getJsonDataToMap("src/test/resources/testdata/apiUserData.json");
    }

    @Test(
            dataProvider = "apiUserCrudData",
            groups = {"framework", "smoke", "regression", "api"},
            description = "Verify JWT login/register and full authenticated CRUD lifecycle against /api/users using Playwright APIRequestContext + JsonPath"
    )
    @Severity(SeverityLevel.CRITICAL)
    public void testAuthAndUserCrudLifecycle(HashMap<String, String> data) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "qa_doc_" + suffix;
        String email = username + "@medcare.test";
        String updatedUsername = "qa_doc_upd_" + suffix;

        APIRequestContext unauthContext = createApiContext();
        APIRequestContext authContext = null;

        try {
            // 1. Register new user
            Map<String, Object> registerPayload = Map.of(
                    "username", username,
                    "email", email,
                    "password", data.get("password"),
                    "role", data.get("role")
            );
            APIResponse registerResp = unauthContext.post(
                    getApiUrl() + "/auth/register",
                    RequestOptions.create().setData(GSON.toJson(registerPayload))
            );
            Assert.assertEquals(registerResp.status(), 201,
                    "POST /auth/register failed: " + registerResp.text());

            String registerBody = registerResp.text();
            String userId = JsonPath.read(registerBody, "$.id");
            Assert.assertNotNull(userId, "Registered user ID must be present");
            Assert.assertEquals(JsonPath.<String>read(registerBody, "$.username"), username);

            // 2. Login to retrieve fresh JWT bearer token
            Map<String, Object> loginPayload = Map.of(
                    "username_or_email", username,
                    "password", data.get("password")
            );
            APIResponse loginResp = unauthContext.post(
                    getApiUrl() + "/auth/login",
                    RequestOptions.create().setData(GSON.toJson(loginPayload))
            );
            Assert.assertEquals(loginResp.status(), 200, "POST /auth/login failed: " + loginResp.text());

            String loginBody = loginResp.text();
            String token = JsonPath.read(loginBody, "$.access_token");
            Assert.assertNotNull(token, "Access token must be returned on login");
            Assert.assertFalse(token.isBlank(), "Access token must not be blank");

            // 3. Verify authenticated GET /users list & GET /users/{id}
            authContext = createAuthenticatedApiContext(token);

            APIResponse listResp = authContext.get(getApiUrl() + "/users");
            Assert.assertEquals(listResp.status(), 200, "GET /users failed: " + listResp.text());
            List<String> allIds = JsonPath.read(listResp.text(), "$[*].id");
            Assert.assertTrue(allIds.contains(userId), "User list should contain newly registered user ID");

            APIResponse getResp = authContext.get(getApiUrl() + "/users/" + userId);
            Assert.assertEquals(getResp.status(), 200, "GET /users/{id} failed: " + getResp.text());
            Assert.assertEquals(JsonPath.<String>read(getResp.text(), "$.email"), email);

            // 4. Update user via PUT /users/{id}
            Map<String, Object> updatePayload = Map.of(
                    "username", updatedUsername,
                    "role", data.get("updatedRole"),
                    "password", data.get("updatedPassword")
            );
            APIResponse putResp = authContext.put(
                    getApiUrl() + "/users/" + userId,
                    RequestOptions.create().setData(GSON.toJson(updatePayload))
            );
            Assert.assertEquals(putResp.status(), 200, "PUT /users/{id} failed: " + putResp.text());
            Assert.assertEquals(JsonPath.<String>read(putResp.text(), "$.username"), updatedUsername);

            // 5. Delete user via DELETE /users/{id} and verify 404
            APIResponse deleteResp = authContext.delete(getApiUrl() + "/users/" + userId);
            Assert.assertEquals(deleteResp.status(), 204, "DELETE /users/{id} should return 204 No Content");

            APIResponse afterDeleteResp = authContext.get(getApiUrl() + "/users/" + userId);
            Assert.assertEquals(afterDeleteResp.status(), 404, "Deleted user should return 404 Not Found");
        } finally {
            if (authContext != null) {
                authContext.dispose();
            }
            unauthContext.dispose();
        }
    }
}

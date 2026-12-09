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
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

@Epic("MedCare API Automation")
@Feature("Clinical NLP Pipeline & Care Plan Synthesis API")
public class ClinicalPipelineApiTest extends TestBase {

    private static final Gson GSON = new Gson();

    @Test(
            groups = {"framework", "regression", "api"},
            description = "Verify clinical case API pipeline: stats, KB diseases, patient creation, case creation, NLP process, plan generation, and approval"
    )
    @Severity(SeverityLevel.CRITICAL)
    public void testPatientCaseProcessGenerateApproveApiFlow() {
        APIRequestContext api = createApiContext();
        try {
            // 1. Check dashboard stats & disease KB endpoints
            APIResponse statsResp = api.get(getApiUrl() + "/stats");
            Assert.assertEquals(statsResp.status(), 200, "GET /stats failed");
            Assert.assertTrue(JsonPath.<Integer>read(statsResp.text(), "$.total_patients") >= 0);

            APIResponse kbResp = api.get(getApiUrl() + "/kb/diseases");
            Assert.assertEquals(kbResp.status(), 200, "GET /kb/diseases failed");
            List<String> diseaseCodes = JsonPath.read(kbResp.text(), "$[*].code");
            Assert.assertFalse(diseaseCodes.isEmpty(), "Disease Knowledge Base should return entries");

            // 2. Create Patient
            Map<String, Object> patientPayload = Map.of(
                    "name", "API Pipeline Patient",
                    "email", "api.pipeline@medcare.test",
                    "age", 58,
                    "sex", "Male",
                    "weight_kg", 72.0,
                    "blood_group", "B+",
                    "allergies", List.of("penicillin")
            );
            APIResponse patientResp = api.post(
                    getApiUrl() + "/patients",
                    RequestOptions.create().setData(GSON.toJson(patientPayload))
            );
            Assert.assertEquals(patientResp.status(), 201, "POST /patients failed: " + patientResp.text());
            String patientId = JsonPath.read(patientResp.text(), "$.id");

            // 3. Create Discharge Case
            String dischargeText = """
                    DISCHARGE SUMMARY
                    PRIMARY DIAGNOSIS:
                    1. Type 2 Diabetes Mellitus
                    2. Hypertension (Known case)
                    DISCHARGE MEDICATIONS:
                    1. Tab Metformin 500mg — Twice daily WITH meals
                    2. Tab Amlodipine 5mg — Once daily
                    ALLERGIES: Penicillin
                    """;
            Map<String, Object> casePayload = Map.of(
                    "patient_id", patientId,
                    "discharge_text", dischargeText
            );
            APIResponse caseResp = api.post(
                    getApiUrl() + "/cases",
                    RequestOptions.create().setData(GSON.toJson(casePayload))
            );
            Assert.assertEquals(caseResp.status(), 201, "POST /cases failed: " + caseResp.text());
            String caseId = JsonPath.read(caseResp.text(), "$.id");
            Assert.assertEquals(JsonPath.<String>read(caseResp.text(), "$.status"), "uploaded");

            // 4. Process Case via NLP + Rule Engine
            APIResponse processResp = api.post(getApiUrl() + "/cases/" + caseId + "/process");
            Assert.assertEquals(processResp.status(), 200, "POST /cases/{id}/process failed: " + processResp.text());
            Assert.assertTrue(JsonPath.<Integer>read(processResp.text(), "$.entities_extracted.diseases") >= 1);

            // 5. Generate Care Plan
            APIResponse generateResp = api.post(getApiUrl() + "/cases/" + caseId + "/generate");
            Assert.assertEquals(generateResp.status(), 200, "POST /cases/{id}/generate failed: " + generateResp.text());
            Assert.assertNotNull(JsonPath.read(generateResp.text(), "$.care_plan_id"));
            Assert.assertNotNull(JsonPath.read(generateResp.text(), "$.plan_data.diet_plan.plan_name"));

            // 6. Approve Care Plan and verify persisted approval state
            Map<String, Object> approvePayload = Map.of(
                    "approved_by", "Dr. API Verifier, MD",
                    "notes", "Verified via automated API suite"
            );
            APIResponse approveResp = api.put(
                    getApiUrl() + "/cases/" + caseId + "/approve",
                    RequestOptions.create().setData(GSON.toJson(approvePayload))
            );
            Assert.assertEquals(approveResp.status(), 200, "PUT /cases/{id}/approve failed: " + approveResp.text());

            APIResponse planResp = api.get(getApiUrl() + "/cases/" + caseId + "/plan");
            Assert.assertEquals(planResp.status(), 200);
            Assert.assertEquals(JsonPath.<Boolean>read(planResp.text(), "$.approved"), Boolean.TRUE);
        } finally {
            api.dispose();
        }
    }
}

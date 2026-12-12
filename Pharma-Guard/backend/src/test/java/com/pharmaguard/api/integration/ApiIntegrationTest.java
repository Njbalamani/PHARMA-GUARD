package com.pharmaguard.api.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pharmaguard.api.client.AiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final String PASSWORD = "PharmaGuard#2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiClient aiClient;

    @Test
    void loginAndAuthenticationBoundaries() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/drugs"))
                .andExpect(status().isUnauthorized());

        String token = login("admin");
        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void roleBasedAccessIsEnforced() throws Exception {
        String auditor = login("auditor");
        String researcher = login("researcher");

        mockMvc.perform(get("/api/drugs").header("Authorization", bearer(auditor)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/drugs").header("Authorization", bearer(auditor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(drugPayload("DEMO-AUD-" + shortId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auth/users").header("Authorization", bearer(researcher)))
                .andExpect(status().isForbidden());

        String admin = login("admin");
        mockMvc.perform(get("/api/audit").header("Authorization", bearer(researcher)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
    }

    @Test
    void drugCrudCreatesVersionHistory() throws Exception {
        String token = login("pv.specialist");
        String code = "TEST-DRUG-" + shortId();
        MvcResult created = mockMvc.perform(post("/api/drugs").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(drugPayload(code)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.drugCode").value(code))
                .andExpect(jsonPath("$.catalogVersion").value(1))
                .andReturn();
        UUID drugId = UUID.fromString(read(created).get("id").asText());

        mockMvc.perform(put("/api/drugs/" + drugId).header("Authorization", bearer(token))
                        .param("changeSummary", "Updated safety text for test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(drugPayload(code).replace("Demo safety information", "Updated demo safety information")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.catalogVersion").value(2));

        mockMvc.perform(get("/api/drugs/" + drugId + "/versions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].versionNumber").value(2));
    }

    @Test
    void caseWorkflowRecalculatesStatusAndWritesAudit() throws Exception {
        String token = login("pv.specialist");
        UUID drugId = firstDrugId(token);

        Map<String, Object> casePayload = Map.of(
                "drugId", drugId.toString(),
                "receivedDate", "2026-11-01",
                "narrative", "Synthetic test narrative: patient reported nausea and fatigue after the demo product.",
                "seriousness", "SERIOUS",
                "severity", "MODERATE",
                "outcome", "RECOVERING",
                "caseType", "Spontaneous",
                "assignedTo", "pv.specialist",
                "patient", Map.of(
                        "ageGroup", "ADULT",
                        "sex", "FEMALE",
                        "country", "Demo",
                        "medicalHistory", "Synthetic history",
                        "concomitantMedications", "Synthetic concomitant medicine"
                ),
                "reporter", Map.of(
                        "name", "Test Reporter",
                        "reporterType", "PHYSICIAN",
                        "organization", "Test Hospital",
                        "email", "reporter@example.invalid",
                        "consentToContact", false
                )
        );
        MvcResult created = mockMvc.perform(post("/api/cases").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(casePayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.caseNumber").isNotEmpty())
                .andReturn();
        UUID caseId = UUID.fromString(read(created).get("id").asText());

        mockMvc.perform(post("/api/cases/" + caseId + "/submit").header("Authorization", bearer(token)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/cases/" + caseId + "/events").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventTerm": "Nausea",
                                  "severity": "MODERATE",
                                  "seriousness": "SERIOUS",
                                  "onsetDate": "2026-11-02",
                                  "outcome": "RECOVERING",
                                  "causality": "POSSIBLE",
                                  "actionTaken": "Demo product paused"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adverseEvents.length()").value(1));

        mockMvc.perform(post("/api/cases/" + caseId + "/submit").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(post("/api/cases/" + caseId + "/start-review").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        mockMvc.perform(post("/api/cases/" + caseId + "/review").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"reviewStage\":\"CLINICAL_REVIEW\",\"comments\":\"Test approval\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/cases/" + caseId + "/close").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.closedDate").isNotEmpty());

        mockMvc.perform(get("/api/audit").param("action", "CASE_CREATED").header("Authorization", bearer(login("admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void sensitivePatientDataIsRoleRestricted() throws Exception {
        String pv = login("pv.specialist");
        MvcResult page = mockMvc.perform(get("/api/cases").header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andReturn();
        UUID caseId = UUID.fromString(read(page).get("content").get(0).get("id").asText());

        mockMvc.perform(get("/api/cases/" + caseId + "/patient").header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudonym").isNotEmpty())
                .andExpect(jsonPath("$.medicalHistory").isNotEmpty());

        mockMvc.perform(get("/api/cases/" + caseId + "/patient").header("Authorization", bearer(login("researcher"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void interactionCheckWarnsOnIncompleteReferenceData() throws Exception {
        String token = login("researcher");
        JsonNode options = read(mockMvc.perform(get("/api/drugs/options").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn());
        UUID cardioquel = null;
        UUID neurovant = null;
        for (JsonNode item : options) {
            if (item.get("name").asText().startsWith("Cardioquel")) {
                cardioquel = UUID.fromString(item.get("id").asText());
            }
            if (item.get("name").asText().startsWith("Neurovant")) {
                neurovant = UUID.fromString(item.get("id").asText());
            }
        }
        assertThat(cardioquel).isNotNull();
        assertThat(neurovant).isNotNull();

        mockMvc.perform(get("/api/interactions/check")
                        .param("drugAId", cardioquel.toString())
                        .param("drugBId", neurovant.toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.interactions[0].validated").value(false))
                .andExpect(jsonPath("$.warnings[0]").isNotEmpty())
                .andExpect(jsonPath("$.disclaimer").isNotEmpty());
    }

    @Test
    void batchTraceAndRecallWorkflow() throws Exception {
        String quality = login("quality.officer");
        MvcResult options = mockMvc.perform(get("/api/drugs/options").header("Authorization", bearer(quality)))
                .andExpect(status().isOk()).andReturn();
        UUID drugId = UUID.fromString(read(options).get(0).get("id").asText());
        String batchNumber = "TEST-BATCH-" + shortId();

        MvcResult created = mockMvc.perform(post("/api/batches").header("Authorization", bearer(quality))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "drugId": "%s",
                                  "batchNumber": "%s",
                                  "manufacturingDate": "2026-01-10",
                                  "expiryDate": "2028-01-10",
                                  "quantityManufactured": 1000,
                                  "quantityAvailable": 1000,
                                  "manufacturingSite": "Test Site",
                                  "storageLocation": "Test Storage",
                                  "releaseDate": "2026-01-20",
                                  "notes": "Test batch"
                                }
                                """.formatted(drugId, batchNumber)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trace.length()").value(2))
                .andReturn();
        UUID batchId = UUID.fromString(read(created).get("id").asText());

        mockMvc.perform(post("/api/batches/" + batchId + "/inspections").header("Authorization", bearer(quality))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspectionDate": "2026-02-01",
                                  "inspectorName": "Test Inspector",
                                  "result": "PASS",
                                  "parameters": "Demo parameters",
                                  "findings": "Test findings"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections.length()").value(1))
                .andExpect(jsonPath("$.trace.length()").value(3));

        mockMvc.perform(post("/api/batches/" + batchId + "/recalls").header("Authorization", bearer(quality))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Test recall workflow",
                                  "classification": "CLASS_II",
                                  "initiatedAt": "2026-03-01",
                                  "quantityAffected": 500,
                                  "regulatoryBody": "Test Authority"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RECALLED"))
                .andExpect(jsonPath("$.recalls.length()").value(1));
    }

    @Test
    void aiEndpointsPersistDecisionSupportOutputs() throws Exception {
        when(aiClient.classify(anyString())).thenReturn(Map.of(
                "predicted_category", "gastrointestinal",
                "confidence", 0.91,
                "model_version", "test-model-1.0",
                "disclaimer", "Decision support only"
        ));
        when(aiClient.summarize(anyString(), anyInt())).thenReturn(Map.of(
                "summary", "Test summary text.",
                "model_version", "test-model-1.0",
                "disclaimer", "Decision support only"
        ));
        when(aiClient.prioritize(any())).thenReturn(Map.of(
                "priority_score", 77,
                "priority_tier", "URGENT",
                "model_version", "test-model-1.0",
                "disclaimer", "Decision support only"
        ));

        String pv = login("pv.specialist");
        UUID caseId = UUID.fromString(read(mockMvc.perform(get("/api/cases").header("Authorization", bearer(pv)))
                .andExpect(status().isOk()).andReturn()).get("content").get(0).get("id").asText());

        mockMvc.perform(post("/api/cases/" + caseId + "/ai/classify").header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predicted_category").value("gastrointestinal"));
        mockMvc.perform(post("/api/cases/" + caseId + "/ai/summarize").header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved_summary").value("Test summary text."));
        mockMvc.perform(post("/api/cases/" + caseId + "/ai/prioritize").header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority_tier").value("URGENT"));

        mockMvc.perform(get("/api/cases/" + caseId).header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiClassifiedCategory").value("gastrointestinal"))
                .andExpect(jsonPath("$.aiSummary").value("Test summary text."))
                .andExpect(jsonPath("$.priorityScore").value(77.0));
    }

    @Test
    void secureDocumentUploadAndDownload() throws Exception {
        String pv = login("pv.specialist");
        UUID drugId = firstDrugId(pv);
        byte[] pdf = "%PDF-1.4\n% demo test document\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "../../unsafe name.pdf", "application/pdf", pdf);

        MvcResult upload = mockMvc.perform(multipart("/api/drugs/" + drugId + "/documents")
                        .file(file)
                        .param("category", "SAFETY")
                        .param("description", "Test upload")
                        .header("Authorization", bearer(pv)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("unsafe name.pdf"))
                .andExpect(jsonPath("$.sha256").isNotEmpty())
                .andReturn();
        String documentId = read(upload).get("id").asText();

        MvcResult download = mockMvc.perform(get("/api/drugs/documents/" + documentId + "/download")
                        .header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(download.getResponse().getContentAsByteArray()).isEqualTo(pdf);

        MockMultipartFile disguised = new MockMultipartFile("file", "fake.pdf", "application/pdf",
                "not a pdf".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/drugs/" + drugId + "/documents")
                        .file(disguised)
                        .header("Authorization", bearer(pv)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void analyticsDashboardAggregatesData() throws Exception {
        String token = login("researcher");
        mockMvc.perform(get("/api/analytics/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDrugs").isNumber())
                .andExpect(jsonPath("$.totalCases").isNumber())
                .andExpect(jsonPath("$.monthlyTrend.length()").value(12))
                .andExpect(jsonPath("$.dataNote").isNotEmpty())
                .andExpect(jsonPath("$.aiDisclaimer").isNotEmpty());
    }

    @Test
    void reportWorkflowEnforcesTransitions() throws Exception {
        String pv = login("pv.specialist");
        MvcResult closedCases = mockMvc.perform(get("/api/cases").param("status", "CLOSED")
                        .header("Authorization", bearer(pv)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andReturn();
        UUID caseId = UUID.fromString(read(closedCases).get("content").get(0).get("id").asText());

        MvcResult created = mockMvc.perform(post("/api/reports/case/" + caseId).header("Authorization", bearer(pv))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reportType": "ICSR",
                                  "regulatoryAuthority": "Test Authority",
                                  "dueDate": "2026-12-31",
                                  "notes": "Test regulatory draft"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        String reportId = read(created).get("id").asText();

        mockMvc.perform(patch("/api/reports/" + reportId + "/status").header("Authorization", bearer(pv))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUBMITTED\"}"))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(patch("/api/reports/" + reportId + "/status").header("Authorization", bearer(pv))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.version").value(2));
    }

    private String login(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return read(result).get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private UUID firstDrugId(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/drugs/options").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return UUID.fromString(read(result).get(0).get("id").asText());
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String drugPayload(String code) {
        return """
                {
                  "drugCode": "%s",
                  "name": "Test Product %s",
                  "brandName": "TestBrand",
                  "genericName": "TestGeneric",
                  "description": "Synthetic test product",
                  "dosageForm": "Tablet",
                  "strength": "10 mg",
                  "route": "Oral",
                  "therapeuticCategory": "Testing",
                  "classification": "PRESCRIPTION",
                  "status": "ACTIVE",
                  "approvalNumber": "TEST-APP-1",
                  "approvalDate": "2025-01-01",
                  "safetyInformation": "Demo safety information",
                  "storageConditions": "Demo storage"
                }
                """.formatted(code, code);
    }
}

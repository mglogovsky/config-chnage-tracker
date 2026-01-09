package com.ohpen.tracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ohpen.tracker.domain.ChangeType;
import com.ohpen.tracker.domain.ConfigCategory;
import com.ohpen.tracker.domain.Criticality;
import com.ohpen.tracker.dto.CreateConfigChangeRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConfigChangeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Nested
    @DisplayName("POST /api/v1/config-changes")
    class CreateConfigChangeTests {

        @Test
        @DisplayName("Should create config change successfully")
        void shouldCreateConfigChangeSuccessfully() throws Exception {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "credit.limit.default",
                    "5000",
                    ChangeType.ADD,
                    ConfigCategory.CREDIT_LIMIT,
                    Criticality.MEDIUM,
                    "Set default credit limit",
                    "test-user"
            );

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.configKey").value("credit.limit.default"))
                    .andExpect(jsonPath("$.newValue").value("5000"))
                    .andExpect(jsonPath("$.previousValue").isEmpty())
                    .andExpect(jsonPath("$.changeType").value("ADD"))
                    .andExpect(jsonPath("$.category").value("CREDIT_LIMIT"))
                    .andExpect(jsonPath("$.timestamp").exists());
        }

        @Test
        @DisplayName("Should auto-calculate previousValue on UPDATE")
        void shouldAutoCalculatePreviousValueOnUpdate() throws Exception {
            CreateConfigChangeRequest addRequest = new CreateConfigChangeRequest(
                    "auto.calc.test",
                    "original-value",
                    ChangeType.ADD,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Initial",
                    "test-user"
            );

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(addRequest)))
                    .andExpect(status().isCreated());

            CreateConfigChangeRequest updateRequest = new CreateConfigChangeRequest(
                    "auto.calc.test",
                    "new-value",
                    ChangeType.UPDATE,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Updated",
                    "test-user"
            );

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.previousValue").value("original-value"))
                    .andExpect(jsonPath("$.newValue").value("new-value"));
        }

        @Test
        @DisplayName("Should return 400 for missing required fields")
        void shouldReturn400ForMissingFields() throws Exception {
            String invalidRequest = """
                {
                    "newValue": "5000"
                }
                """;

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidRequest))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.fieldErrors").isArray())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(greaterThan(0))));
        }

        @Test
        @DisplayName("Should return 409 for invalid state transition")
        void shouldReturn409ForInvalidStateTransition() throws Exception {
            CreateConfigChangeRequest createRequest = new CreateConfigChangeRequest(
                    "unique.config.key.1",
                    "initial",
                    ChangeType.ADD,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Initial creation",
                    "test-user"
            );

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value(containsString("already exists")));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/config-changes/{id}")
    class GetConfigChangeByIdTests {

        @Test
        @DisplayName("Should return config change by ID")
        void shouldReturnConfigChangeById() throws Exception {
            CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                    "unique.config.key.2",
                    "value",
                    ChangeType.ADD,
                    ConfigCategory.GENERAL,
                    Criticality.LOW,
                    "Test",
                    "test-user"
            );

            MvcResult createResult = mockMvc.perform(post("/api/v1/config-changes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andReturn();

            String responseJson = createResult.getResponse().getContentAsString();
            String id = objectMapper.readTree(responseJson).get("id").asText();

            mockMvc.perform(get("/api/v1/config-changes/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.configKey").value("unique.config.key.2"));
        }

        @Test
        @DisplayName("Should return 404 for non-existent ID")
        void shouldReturn404ForNonExistentId() throws Exception {
            mockMvc.perform(get("/api/v1/config-changes/{id}", "00000000-0000-0000-0000-000000000000"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.traceId").exists());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/config-changes")
    class ListConfigChangesTests {

        @Test
        @DisplayName("Should list config changes with pagination")
        void shouldListConfigChangesWithPagination() throws Exception {
            for (int i = 0; i < 3; i++) {
                CreateConfigChangeRequest request = new CreateConfigChangeRequest(
                        "list.test.key." + i,
                        "value" + i,
                        ChangeType.ADD,
                        ConfigCategory.GENERAL,
                        Criticality.LOW,
                        "Test " + i,
                        "test-user"
                );
                mockMvc.perform(post("/api/v1/config-changes")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isCreated());
            }

            mockMvc.perform(get("/api/v1/config-changes")
                            .param("page", "0")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.pageNumber").value(0))
                    .andExpect(jsonPath("$.pageSize").value(10))
                    .andExpect(jsonPath("$.totalElements").isNumber());
        }

        @Test
        @DisplayName("Should filter by change type")
        void shouldFilterByChangeType() throws Exception {
            mockMvc.perform(get("/api/v1/config-changes")
                            .param("changeType", "ADD"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].changeType", everyItem(equalTo("ADD"))));
        }
    }
}

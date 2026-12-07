package com.assessment.platform.integration;

import com.assessment.platform.repository.QuestionRepository;
import com.assessment.platform.repository.TmtLayoutRepository;
import com.assessment.platform.repository.TmtNormRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("dev")
class AssessmentFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private MockMvc mockMvc;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private TmtLayoutRepository tmtLayoutRepository;
    @Autowired private TmtNormRepository tmtNormRepository;

    @Test
    void flywayMigrationsSeed120QuestionsLayoutsAndEmptyNorms() throws Exception {
        assertThat(questionRepository.count()).isEqualTo(120L);
        assertThat(tmtLayoutRepository.count()).isEqualTo(4L);
        assertThat(tmtNormRepository.count()).isEqualTo(0L);

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/schools").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/cohorts/attempts"))
                .andExpect(status().isUnauthorized());
    }
}


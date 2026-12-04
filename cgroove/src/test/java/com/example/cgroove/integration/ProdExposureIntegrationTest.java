package com.example.cgroove.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영(prod) 설정 파일 그대로 띄웠을 때 외부에 열리는 관리 · 문서 경로를 확인한다.
 * DB 접속 정보만 H2로 바꾸고(@SpringBootTest properties가 application-prod.yml보다 우선), 나머지는 운영 설정 그대로다.
 */
@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:prodexposure;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "JWT_SECRET=thisIsATestSecretKeyForCGrooveProjectMustBeLongEnough",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProdExposureIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("운영: health는 인증 없이 200")
    void health_isOpen() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/prometheus", "/actuator/metrics", "/v3/api-docs"})
    @DisplayName("운영: 메트릭 · API 문서는 인증 없이 200을 주지 않는다")
    void internalEndpoints_areClosed(String path) throws Exception {
        int status = mockMvc.perform(get(path)).andReturn().getResponse().getStatus();
        assertThat(status).as(path).isNotEqualTo(200);
    }
}

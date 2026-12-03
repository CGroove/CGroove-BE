package com.example.cgroove.integration;

import com.example.cgroove.dto.auth.LoginRequest;
import com.example.cgroove.dto.auth.SignupRequest;
import com.example.cgroove.dto.club.ClubCreateRequest;
import com.example.cgroove.dto.event.EventCreateRequest;
import com.example.cgroove.dto.post.PostCreateRequest;
import com.example.cgroove.enums.ClubType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CLUB 범위 게시글 · 행사는 그 동아리의 ACTIVE 멤버만 작성 · 상세 조회할 수 있다.
 * 보안 필터를 켠 상태로 실제 가입 상태(없음 · PENDING · ACTIVE 리더)를 만들어 검증한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class ClubScopeIntegrationTest {

    private static final String PASSWORD = "password1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String leaderToken;
    private String outsiderToken;
    private String pendingToken;
    private long clubId;

    @BeforeEach
    void setUp() throws Exception {
        leaderToken = signupAndLogin("leader@test.com", "leader");
        clubId = createClub(leaderToken);

        outsiderToken = signupAndLogin("outsider@test.com", "outsider");

        pendingToken = signupAndLogin("pending@test.com", "pending");
        mockMvc.perform(post("/clubs/{clubId}/apply", clubId).header("Authorization", "Bearer " + pendingToken))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("동아리 멤버가 아니면 CLUB 범위 게시글 작성 403")
    void createClubPost_NotMember_Returns403() throws Exception {
        createPost(outsiderToken, status().isForbidden());
        createPost(pendingToken, status().isForbidden());
        createPost(leaderToken, status().isCreated());
    }

    @Test
    @DisplayName("동아리 멤버가 아니면 CLUB 범위 행사 작성 403")
    void createClubEvent_NotMember_Returns403() throws Exception {
        createEvent(outsiderToken, status().isForbidden());
        createEvent(pendingToken, status().isForbidden());
        createEvent(leaderToken, status().isCreated());
    }

    @Test
    @DisplayName("동아리 멤버가 아니면 CLUB 범위 게시글 상세 조회 403")
    void getClubPost_NotMember_Returns403() throws Exception {
        long postId = readData(createPost(leaderToken, status().isCreated())).get("postId").asLong();

        mockMvc.perform(get("/posts/{postId}", postId).header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/posts/{postId}", postId).header("Authorization", "Bearer " + pendingToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/posts/{postId}", postId).header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("동아리 멤버가 아니면 CLUB 범위 행사 상세 조회 403")
    void getClubEvent_NotMember_Returns403() throws Exception {
        long eventId = readData(createEvent(leaderToken, status().isCreated())).get("eventId").asLong();

        mockMvc.perform(get("/events/{eventId}", eventId).header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/events/{eventId}", eventId).header("Authorization", "Bearer " + pendingToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/events/{eventId}", eventId).header("Authorization", "Bearer " + leaderToken))
                .andExpect(status().isOk());
    }

    private MvcResult createPost(String token, ResultMatcher expected) throws Exception {
        PostCreateRequest request = PostCreateRequest.builder()
                .scope("CLUB").clubId(clubId).title("Title").content("Content")
                .build();
        return mockMvc.perform(multipart("/posts")
                        .file(jsonPart(request))
                        .header("Authorization", "Bearer " + token))
                .andExpect(expected)
                .andReturn();
    }

    private MvcResult createEvent(String token, ResultMatcher expected) throws Exception {
        LocalDateTime startsAt = LocalDateTime.now().plusDays(7);
        EventCreateRequest request = EventCreateRequest.builder()
                .scope("CLUB").clubId(clubId).type("WORKSHOP").title("Title").content("Content")
                .capacity(10L).startsAt(startsAt).endsAt(startsAt.plusHours(2))
                .build();
        return mockMvc.perform(multipart("/events")
                        .file(jsonPart(request))
                        .header("Authorization", "Bearer " + token))
                .andExpect(expected)
                .andReturn();
    }

    private String signupAndLogin(String email, String nickname) throws Exception {
        mockMvc.perform(multipart("/auth/signup").file(jsonPart(new SignupRequest(email, PASSWORD, nickname))))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(login).get("accessToken").asText();
    }

    private long createClub(String token) throws Exception {
        ClubCreateRequest request = ClubCreateRequest.builder()
                .clubName("Test Crew")
                .clubType(ClubType.CREW)
                .intro("intro")
                .build();
        MvcResult result = mockMvc.perform(multipart("/clubs")
                        .file(jsonPart(request))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();
        return readData(result).get("clubId").asLong();
    }

    private MockMultipartFile jsonPart(Object body) throws Exception {
        return new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(body));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }
}

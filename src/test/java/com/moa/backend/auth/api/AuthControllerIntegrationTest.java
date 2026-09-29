package com.moa.backend.auth.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moa.backend.auth.application.KakaoAccount;
import com.moa.backend.auth.application.KakaoAccountClient;
import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private KakaoAccountClient kakaoAccountClient;

    @Test
    void createsUserAndAllowsOnlyItsIssuedTokenToReadCurrentUser() throws Exception {
        when(kakaoAccountClient.getAccount("test")).thenReturn(new KakaoAccount("test-kakao-101", "첫 사용자", "https://example.com/profile.png"));

        JsonNode login = login("test");
        String accessToken = login.path("data").path("accessToken").asText();
        Long userId = login.path("data").path("user").path("id").asLong();

        assertThat(login.path("data").path("newUser").asBoolean()).isTrue();
        assertThat(login.path("data").path("tokenType").asText()).isEqualTo("Bearer");
        assertThat(login.path("data").path("expiresAt").asText()).isNotBlank();
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId))
                .andExpect(jsonPath("$.data.nickname").value("첫 사용자"))
                .andExpect(jsonPath("$.data.profileImageUrl").value("https://example.com/profile.png"));
    }

    @Test
    void repeatedLoginUpdatesProfileWithoutCreatingAnotherUser() throws Exception {
        when(kakaoAccountClient.getAccount("test")).thenReturn(
                new KakaoAccount("test-kakao-102", "처음 이름", null),
                new KakaoAccount("test-kakao-102", "바뀐 이름", "https://example.com/new.png")
        );

        JsonNode first = login("test");
        JsonNode second = login("test");

        assertThat(second.path("data").path("newUser").asBoolean()).isFalse();
        assertThat(second.path("data").path("user").path("id").asLong()).isEqualTo(first.path("data").path("user").path("id").asLong());
        assertThat(second.path("data").path("user").path("nickname").asText()).isEqualTo("바뀐 이름");
        assertThat(appUserJpaRepository.findByKakaoId("test-kakao-102")).isPresent();
    }

    @Test
    void rejectsMissingAndInvalidKakaoTokens() throws Exception {
        mockMvc.perform(post("/api/v1/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessToken\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.accessToken").exists());

        when(kakaoAccountClient.getAccount("invalid")).thenThrow(new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN));
        mockMvc.perform(post("/api/v1/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessToken\":\"invalid\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_KAKAO_TOKEN"));
    }

    @Test
    void requiresAValidMoaJwtForProtectedApis() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/unknown"))
                .andExpect(status().isUnauthorized());

        Instant now = Instant.now();
        JwtClaimsSet wrongAudience = JwtClaimsSet.builder().issuer("moa").subject("1").audience(List.of("other-api"))
                .issuedAt(now).expiresAt(now.plusSeconds(60)).build();
        String wrongAudienceToken = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), wrongAudience)).getTokenValue();
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + wrongAudienceToken))
                .andExpect(status().isUnauthorized());

        JwtClaimsSet expired = JwtClaimsSet.builder().issuer("moa").subject("1").audience(List.of("moa-api"))
                .issuedAt(now.minusSeconds(120)).expiresAt(now.minusSeconds(60)).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expired)).getTokenValue();
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode login(String kakaoAccessToken) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("accessToken", kakaoAccessToken))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }
}

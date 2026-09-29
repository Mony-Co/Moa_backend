package com.moa.backend.auth.infrastructure;

import com.moa.backend.auth.application.KakaoAccount;
import com.moa.backend.auth.application.KakaoAccountClient;
import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Component
public class KakaoApiAccountClient implements KakaoAccountClient {
    private final RestClient restClient;
    private final String appId;

    @Autowired
    public KakaoApiAccountClient(@Value("${moa.kakao.app-id:}") String appId) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.appId = appId;
    }

    KakaoApiAccountClient(RestClient restClient, String appId) {
        this.restClient = restClient;
        this.appId = appId;
    }

    @Override
    public KakaoAccount getAccount(String accessToken) {
        if (appId.isBlank()) {
            throw new BusinessException(ErrorCode.KAKAO_UNAVAILABLE);
        }

        try {
            JsonNode tokenInfo = restClient.get()
                    .uri("https://kapi.kakao.com/v1/user/access_token_info")
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(JsonNode.class);
            if (tokenInfo == null || !appId.equals(tokenInfo.path("app_id").asText()) || !tokenInfo.path("id").canConvertToLong()) {
                throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
            }

            JsonNode userInfo = restClient.get()
                    .uri("https://kapi.kakao.com/v2/user/me?secure_resource=true")
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(JsonNode.class);
            if (userInfo == null || !tokenInfo.path("id").asText().equals(userInfo.path("id").asText())) {
                throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
            }

            JsonNode profile = userInfo.path("kakao_account").path("profile");
            String nickname = profile.path("nickname").asText("").trim();
            if (nickname.isBlank()) {
                nickname = "카카오 사용자";
            }
            int length = nickname.offsetByCodePoints(0, Math.min(50, nickname.codePointCount(0, nickname.length())));
            String profileImageUrl = profile.path("profile_image_url").asText(null);
            return new KakaoAccount(userInfo.path("id").asText(), nickname.substring(0, length), profileImageUrl);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().is4xxClientError() && exception.getStatusCode().value() != 429) {
                throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
            }
            throw new BusinessException(ErrorCode.KAKAO_UNAVAILABLE);
        } catch (RestClientException exception) {
            throw new BusinessException(ErrorCode.KAKAO_UNAVAILABLE);
        }
    }
}

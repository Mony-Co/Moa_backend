package com.moa.backend.auth.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.moa.backend.auth.application.KakaoAccount;
import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KakaoApiAccountClientTest {

    @Test
    void verifiesKakaoAppAndUserBeforeReadingProfile() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        KakaoApiAccountClient client = new KakaoApiAccountClient(builder.build(), "1234");
        server.expect(once(), requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
                .andExpect(header("Authorization", "Bearer test"))
                .andRespond(withSuccess("{\"id\":101,\"app_id\":1234,\"expires_in\":1000}", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("https://kapi.kakao.com/v2/user/me?secure_resource=true"))
                .andRespond(withSuccess("{\"id\":101,\"kakao_account\":{\"profile\":{\"nickname\":\"모아\",\"profile_image_url\":\"https://example.com/profile.png\"}}}", MediaType.APPLICATION_JSON));

        KakaoAccount account = client.getAccount("test");

        assertThat(account.getId()).isEqualTo("101");
        assertThat(account.getNickname()).isEqualTo("모아");
        assertThat(account.getProfileImageUrl()).isEqualTo("https://example.com/profile.png");
        server.verify();
    }

    @Test
    void rejectsTokenIssuedForAnotherKakaoApp() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        KakaoApiAccountClient client = new KakaoApiAccountClient(builder.build(), "1234");
        server.expect(once(), requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
                .andRespond(withSuccess("{\"id\":101,\"app_id\":9999}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getAccount("test"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> assertThat(exception.errorCode()).isEqualTo(ErrorCode.INVALID_KAKAO_TOKEN));
        server.verify();
    }

    @Test
    void distinguishesInvalidTokenFromKakaoFailure() {
        RestClient.Builder invalidBuilder = RestClient.builder();
        MockRestServiceServer invalidServer = MockRestServiceServer.bindTo(invalidBuilder).build();
        KakaoApiAccountClient invalidClient = new KakaoApiAccountClient(invalidBuilder.build(), "1234");
        invalidServer.expect(once(), requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
                .andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> invalidClient.getAccount("test"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> assertThat(exception.errorCode()).isEqualTo(ErrorCode.INVALID_KAKAO_TOKEN));
        invalidServer.verify();

        RestClient.Builder failureBuilder = RestClient.builder();
        MockRestServiceServer failureServer = MockRestServiceServer.bindTo(failureBuilder).build();
        KakaoApiAccountClient failureClient = new KakaoApiAccountClient(failureBuilder.build(), "1234");
        failureServer.expect(once(), requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> failureClient.getAccount("test"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> assertThat(exception.errorCode()).isEqualTo(ErrorCode.KAKAO_UNAVAILABLE));
        failureServer.verify();
    }
}

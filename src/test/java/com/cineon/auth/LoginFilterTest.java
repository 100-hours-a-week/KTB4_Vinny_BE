package com.cineon.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoginFilterTest {
    private final AuthenticationManager manager = mock(AuthenticationManager.class);
    private final LoginFilter filter = new LoginFilter(
            manager, mock(AuthenticationSuccessHandler.class), mock(AuthenticationFailureHandler.class));

    @Test @DisplayName("JSON 로그인 요청을 인증 토큰으로 변환한다")
    void authenticate() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
        request.setContentType("application/json");
        request.setContent("{\"email\":\"user@example.com\",\"password\":\"password\"}".getBytes());
        when(manager.authenticate(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Authentication authentication = filter.attemptAuthentication(request, new MockHttpServletResponse());

        assertThat(authentication.getPrincipal()).isEqualTo("user@example.com");
        assertThat(authentication.getCredentials()).isEqualTo("password");
    }

    @Test @DisplayName("POST가 아니거나 JSON 구조가 잘못되면 인증 요청을 거절한다")
    void invalidRequest() {
        assertThatThrownBy(() -> filter.attemptAuthentication(
                new MockHttpServletRequest("GET", "/login"), new MockHttpServletResponse()))
                .isInstanceOf(AuthenticationServiceException.class);
        MockHttpServletRequest malformed = new MockHttpServletRequest("POST", "/login");
        malformed.setContent("{".getBytes());
        assertThatThrownBy(() -> filter.attemptAuthentication(malformed, new MockHttpServletResponse()))
                .isInstanceOf(AuthenticationServiceException.class);
    }
}

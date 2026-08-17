package com.cineon.auth;

import com.cineon.exception.ErrorCode;
import com.cineon.user.User;
import com.cineon.user.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static com.cineon.support.TestFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AuthenticationHandlerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test @DisplayName("로그인 성공 시 최근 로그인 시간을 갱신하고 JWT 쿠키를 발급한다")
    void loginSuccess() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        UserService userService = mock(UserService.class);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        LoginSuccessHandler handler = new LoginSuccessHandler(jwtUtil, objectMapper, userService, cookieService);
        User user = user(1);
        var principal = new CustomUserDetails(user);
        var authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        when(jwtUtil.createAccessToken(user.getEmail(), "ROLE_USER")).thenReturn("jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        verify(userService).updateLastLoginAt(1L);
        verify(cookieService).addAccessToken(response, "jwt");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("success");
    }

    @Test @DisplayName("로그인 실패는 입력 오류 응답을 반환한다")
    void loginFailure() throws Exception {
        LoginFailureHandler handler = new LoginFailureHandler(objectMapper);
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationFailure(new MockHttpServletRequest(), response, new BadCredentialsException("bad"));
        assertThat(response.getStatus()).isEqualTo(ErrorCode.LOGIN_INPUT_INVALID.getStatus().value());
        assertThat(response.getContentAsString()).contains(ErrorCode.LOGIN_INPUT_INVALID.getMessage());
    }

    @Test @DisplayName("인증 진입점은 JWT 오류 코드가 있으면 해당 오류를, 없으면 토큰 없음 오류를 반환한다")
    void authenticationEntryPoint() throws Exception {
        RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE, ErrorCode.EXPIRED_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        entryPoint.commence(request, response, new BadCredentialsException("bad"));
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains(ErrorCode.EXPIRED_TOKEN.getMessage());

        MockHttpServletResponse missingResponse = new MockHttpServletResponse();
        entryPoint.commence(new MockHttpServletRequest(), missingResponse, new BadCredentialsException("bad"));
        assertThat(missingResponse.getContentAsString()).contains(ErrorCode.TOKEN_NOT_FOUND.getMessage());
    }
}

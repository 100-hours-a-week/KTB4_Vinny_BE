package com.cineon.auth;

import com.cineon.exception.ErrorCode;
import com.cineon.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationErrorTest {

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final JwtCookieService jwtCookieService = mock(JwtCookieService.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtFilter jwtFilter = new JwtFilter(jwtUtil, jwtCookieService, userRepository);

    @Test
    void 만료된_토큰은_EXPIRED_TOKEN으로_전달한다() throws Exception {
        MockHttpServletRequest request = protectedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        String token = "expired-token";

        when(jwtCookieService.resolveAccessToken(request)).thenReturn(Optional.of(token));
        when(jwtUtil.getClaims(token)).thenThrow(mock(ExpiredJwtException.class));

        jwtFilter.doFilter(request, response, new MockFilterChain());

        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE))
                .isEqualTo(ErrorCode.EXPIRED_TOKEN);
    }

    @Test
    void 잘못된_토큰은_INVALID_TOKEN으로_전달한다() throws Exception {
        MockHttpServletRequest request = protectedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        String token = "invalid-token";

        when(jwtCookieService.resolveAccessToken(request)).thenReturn(Optional.of(token));
        when(jwtUtil.getClaims(token)).thenThrow(new MalformedJwtException("invalid"));

        jwtFilter.doFilter(request, response, new MockFilterChain());

        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE))
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    void 인증_오류별로_서로_다른_응답을_반환한다() throws Exception {
        assertAuthenticationError(ErrorCode.EXPIRED_TOKEN, "인증이 만료되었습니다.");
        assertAuthenticationError(ErrorCode.INVALID_TOKEN, "인증 정보가 유효하지 않습니다.");
        assertAuthenticationError(null, "인증 정보가 없습니다.");
    }

    private void assertAuthenticationError(ErrorCode errorCode, String expectedMessage) throws Exception {
        MockHttpServletRequest request = protectedRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        if (errorCode != null) {
            request.setAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE, errorCode);
        }

        new RestAuthenticationEntryPoint(new ObjectMapper())
                .commence(request, response, null);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains(expectedMessage);
    }

    private MockHttpServletRequest protectedRequest() {
        return new MockHttpServletRequest("GET", "/users/me");
    }
}

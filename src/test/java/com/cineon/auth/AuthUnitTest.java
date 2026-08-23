package com.cineon.auth;

import com.cineon.enums.UserStatus;
import com.cineon.exception.ErrorCode;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.UserRole;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import java.util.Base64;
import java.util.Optional;

import static com.cineon.support.TestFixtures.user;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthUnitTest {
    private static final String SECRET = Base64.getEncoder().encodeToString(
            "a-very-long-secret-key-for-hs256-tests".getBytes());
    @Mock UserRepository userRepository;

    @AfterEach void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test @DisplayName("JWT 액세스 토큰에 사용자명, 역할, 토큰 타입을 담는다")
    void jwtRoundTrip() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
        Claims claims = jwtUtil.getClaims(jwtUtil.createAccessToken("a@b.com", "ROLE_USER"));
        assertThat(claims.getSubject()).isEqualTo("a@b.com");
        assertThat(claims.get("role", String.class)).isEqualTo("ROLE_USER");
        assertThat(claims.get("tokenType", String.class)).isEqualTo("ACCESS");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test @DisplayName("쿠키 서비스는 토큰 쿠키를 추가, 조회, 삭제한다")
    void cookieLifecycle() {
        JwtCookieService service = new JwtCookieService("token", "/api", "Lax", true, 60_000);
        MockHttpServletResponse response = new MockHttpServletResponse();
        service.addAccessToken(response, "jwt");
        assertThat(response.getHeader("Set-Cookie"))
                .contains("token=jwt", "Path=/api", "Max-Age=60", "HttpOnly", "Secure", "SameSite=Lax");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"), new Cookie("token", "jwt"));
        assertThat(service.resolveAccessToken(request)).contains("jwt");
        assertThat(service.resolveAccessToken(new MockHttpServletRequest())).isEmpty();

        MockHttpServletRequest blankTokenRequest = new MockHttpServletRequest();
        blankTokenRequest.setCookies(new Cookie("token", " "));
        assertThat(service.resolveAccessToken(blankTokenRequest)).isEmpty();

        service.deleteAccessToken(response);
        assertThat(response.getHeaders("Set-Cookie").get(1)).contains("Max-Age=0");
    }

    @Test @DisplayName("CustomUserDetails는 사용자 정보와 활성 상태를 노출한다")
    void userDetails() {
        User user = user(1);
        CustomUserDetails details = new CustomUserDetails(user);
        assertThat(details.getUserId()).isEqualTo(1);
        assertThat(details.getUsername()).isEqualTo(user.getEmail());
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
        assertThat(details.isEnabled()).isTrue();
        ReflectionTestUtils.setField(user, "status", UserStatus.SUSPENDED);
        assertThat(details.isEnabled()).isFalse();
    }

    @Test @DisplayName("UserDetailsService는 이메일로 사용자를 조회한다")
    void loadUser() {
        User user = user(1);
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        assertThat(service.loadUserByUsername(user.getEmail()).getUsername()).isEqualTo(user.getEmail());
        when(userRepository.findByEmail("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test @DisplayName("유효한 JWT 쿠키는 SecurityContext에 인증을 설정한다")
    void jwtFilterAuthenticates() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(jwtUtil, cookieService, userRepository);
        User user = user(1);
        String token = jwtUtil.createAccessToken(user.getEmail(), UserRole.USER.getAuthority());
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of(token));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(new MockHttpServletRequest("GET", "/api/users/me"), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo(user.getEmail());
        verify(chain).doFilter(any(), any());
    }

    @Test @DisplayName("변조된 JWT는 쿠키를 삭제하고 인증하지 않는다")
    void jwtFilterRejectsInvalidToken() throws Exception {
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(new JwtUtil(SECRET, 60_000), cookieService, userRepository);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of("invalid-token"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isNotNull();
        verify(cookieService).deleteAccessToken(response);
    }

    @Test @DisplayName("JWT 쿠키가 없으면 인증 처리 없이 필터 체인을 진행한다")
    void jwtFilterWithoutCookie() throws Exception {
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(new JwtUtil(SECRET, 60_000), cookieService, userRepository);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.empty());
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(new MockHttpServletRequest("GET", "/api/movies"), new MockHttpServletResponse(), chain);
        verify(chain).doFilter(any(), any());
        verifyNoInteractions(userRepository);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test @DisplayName("로그인과 CSRF 경로는 JWT 쿠키를 조회하지 않고 통과시킨다")
    void jwtFilterSkipsPublicPath() throws Exception {
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(new JwtUtil(SECRET, 60_000), cookieService, userRepository);
        FilterChain chain = mock(FilterChain.class);
        for (String path : new String[]{"/sign-up", "/login", "/csrf", "/h2-console/login.do"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
            request.setServletPath(path);
            filter.doFilter(request, new MockHttpServletResponse(), chain);
        }
        verify(chain, times(4)).doFilter(any(), any());
        verifyNoInteractions(cookieService, userRepository);
    }

    @Test @DisplayName("만료된 JWT는 만료 오류를 기록하고 쿠키를 삭제한다")
    void jwtFilterRejectsExpiredToken() throws Exception {
        JwtUtil expiredUtil = new JwtUtil(SECRET, -1);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(expiredUtil, cookieService, userRepository);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of(
                expiredUtil.createAccessToken("user@example.com", "ROLE_USER")));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, mock(FilterChain.class));
        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isEqualTo(ErrorCode.EXPIRED_TOKEN);
        verify(cookieService).deleteAccessToken(response);
    }

    @Test @DisplayName("비활성 사용자 토큰은 인증하지 않고 무효화한다")
    void jwtFilterRejectsInactiveUser() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        JwtFilter filter = new JwtFilter(jwtUtil, cookieService, userRepository);
        User user = user(1);
        ReflectionTestUtils.setField(user, "status", UserStatus.SUSPENDED);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of(
                jwtUtil.createAccessToken(user.getEmail(), "ROLE_USER")));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, mock(FilterChain.class));
        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isEqualTo(ErrorCode.INVALID_TOKEN);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cookieService).deleteAccessToken(response);
    }

    @Test @DisplayName("ACCESS 타입이 아닌 JWT는 무효화한다")
    void jwtFilterRejectsWrongTokenType() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        Claims claims = mock(Claims.class);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of("token"));
        when(jwtUtil.getClaims("token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("user@example.com");
        when(claims.get("tokenType", String.class)).thenReturn("REFRESH");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtFilter(jwtUtil, cookieService, userRepository)
                .doFilter(request, response, mock(FilterChain.class));

        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isEqualTo(ErrorCode.INVALID_TOKEN);
        verifyNoInteractions(userRepository);
        verify(cookieService).deleteAccessToken(response);
    }

    @Test @DisplayName("subject가 없는 ACCESS JWT는 무효화한다")
    void jwtFilterRejectsMissingSubject() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        Claims claims = mock(Claims.class);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of("token"));
        when(jwtUtil.getClaims("token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtFilter(jwtUtil, cookieService, userRepository)
                .doFilter(request, response, mock(FilterChain.class));

        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isEqualTo(ErrorCode.INVALID_TOKEN);
        verifyNoInteractions(userRepository);
        verify(cookieService).deleteAccessToken(response);
    }

    @Test @DisplayName("토큰 사용자가 DB에 없으면 JWT를 무효화한다")
    void jwtFilterRejectsMissingUser() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtCookieService cookieService = mock(JwtCookieService.class);
        Claims claims = mock(Claims.class);
        when(cookieService.resolveAccessToken(any())).thenReturn(Optional.of("token"));
        when(jwtUtil.getClaims("token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("missing@example.com");
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtFilter(jwtUtil, cookieService, userRepository)
                .doFilter(request, response, mock(FilterChain.class));

        assertThat(request.getAttribute(JwtFilter.JWT_ERROR_CODE_ATTRIBUTE)).isEqualTo(ErrorCode.INVALID_TOKEN);
        verify(cookieService).deleteAccessToken(response);
    }
}

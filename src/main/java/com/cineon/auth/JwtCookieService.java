package com.cineon.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

@Component
public class JwtCookieService {

    private final String cookieName;
    private final String cookiePath;
    private final String sameSite;
    private final boolean secure;
    private final Duration maxAge;

    public JwtCookieService(
            @Value("${app.auth.cookie.name:access_token}") String cookieName,
            @Value("${app.auth.cookie.path:/api}") String cookiePath,
            @Value("${app.auth.cookie.same-site:Lax}") String sameSite,
            @Value("${app.auth.cookie.secure:false}") boolean secure,
            @Value("${spring.jwt.access-token-expire-time}") long accessTokenExpireTime
    ) {
        this.cookieName = cookieName;
        this.cookiePath = cookiePath;
        this.sameSite = sameSite;
        this.secure = secure;
        this.maxAge = Duration.ofMillis(accessTokenExpireTime);
    }

    public void addAccessToken(HttpServletResponse response, String accessToken) {
        addCookie(response, accessToken, maxAge);
    }

    public void deleteAccessToken(HttpServletResponse response) {
        addCookie(response, "", Duration.ZERO);
    }

    public Optional<String> resolveAccessToken(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> !value.isBlank())
                .findFirst();
    }

    private void addCookie(HttpServletResponse response, String value, Duration cookieMaxAge) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(cookiePath)
                .maxAge(cookieMaxAge)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}

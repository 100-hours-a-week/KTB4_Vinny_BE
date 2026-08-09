package com.cineon.auth;

import com.cineon.enums.UserStatus;
import com.cineon.exception.ErrorCode;
import com.cineon.user.UserRepository;
import com.cineon.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtFilter extends OncePerRequestFilter {

    static final String JWT_ERROR_CODE_ATTRIBUTE = "jwtErrorCode";

    private final JwtUtil jwtUtil;
    private final JwtCookieService jwtCookieService;
    private final UserRepository userRepository;

    public JwtFilter(JwtUtil jwtUtil, JwtCookieService jwtCookieService, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.jwtCookieService = jwtCookieService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();


        if(path.equals("/sign-up") ||
            path.equals("/login")||
            path.equals("/csrf") ||
            path.startsWith("/h2-console")) {
            filterChain.doFilter(request, response);
            return;
        }

        String accessToken = jwtCookieService.resolveAccessToken(request).orElse(null);
        if (accessToken == null) {
            filterChain.doFilter(request, response);
            return;
        }

        Claims claims;
        try {
            claims = jwtUtil.getClaims(accessToken);
        } catch (ExpiredJwtException e) {
            handleInvalidToken(request, response, ErrorCode.EXPIRED_TOKEN);
            filterChain.doFilter(request, response);
            return;
        } catch (JwtException | IllegalArgumentException e) {
            handleInvalidToken(request, response, ErrorCode.INVALID_TOKEN);
            filterChain.doFilter(request, response);
            return;
        }

        String email = claims.getSubject();
        String tokenType = claims.get("tokenType", String.class);

        if (!"ACCESS".equals(tokenType) || email == null) {
            handleInvalidToken(request, response, ErrorCode.INVALID_TOKEN);
            filterChain.doFilter(request, response);
            return;
        }

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            handleInvalidToken(request, response, ErrorCode.INVALID_TOKEN);
            filterChain.doFilter(request, response);
            return;
        }

        CustomUserDetails userDetails = new CustomUserDetails(user);

        Authentication auth =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(auth);
        filterChain.doFilter(request, response);
    }

    private void handleInvalidToken(
            HttpServletRequest request,
            HttpServletResponse response,
            ErrorCode errorCode
    ) {
        request.setAttribute(JWT_ERROR_CODE_ATTRIBUTE, errorCode);
        SecurityContextHolder.clearContext();
        jwtCookieService.deleteAccessToken(response);
    }
}

package com.cineon.auth;

import com.cineon.enums.UserStatus;
import com.cineon.user.UserRepository;
import com.cineon.user.User;
import com.cineon.user.exception.UserNotFoundException;
import io.jsonwebtoken.Claims;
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

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtFilter(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();


        if(path.equals("/sign-up") ||
            path.equals("/login")||
            path.startsWith("/h2-console")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authorization = request.getHeader("Authorization");

        if (authorization == null || authorization.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!authorization.startsWith("Bearer ")) {
            sendUnauthorized(response, "유효하지 않은 토큰");
            return;
        }

        String accessToken = authorization.substring(7).trim();

        if (accessToken.isBlank()) {
            sendUnauthorized(response, "토큰이 비어있습니다");
            return;
        }

        try {
            Claims claims = jwtUtil.getClaims(accessToken);

            String email = claims.getSubject();
            String tokenType = claims.get("tokenType", String.class);

            if (!"ACCESS".equals(tokenType)) {
                sendUnauthorized(response, "유효하지 않은 토큰");
                return;
            }

            User user = userRepository.findByEmail(email)
                    .orElseThrow(UserNotFoundException::new);

            if (user.getStatus() != UserStatus.ACTIVE) {
                sendUnauthorized(response, "비활성화된 계정입니다.");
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

        } catch (Exception e) {
            e.printStackTrace();
            sendUnauthorized(response, "토큰 만료 또는 유효하지 않은 토큰");
        }
    }

    private void sendUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}

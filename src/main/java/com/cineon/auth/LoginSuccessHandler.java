package com.cineon.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.cineon.response.ApiResponse;
import com.cineon.user.UserService;
import com.cineon.user.dto.response.UserSignInResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final UserService userService;

    public LoginSuccessHandler(JwtUtil jwtUtil, ObjectMapper objectMapper, @Lazy UserService userService) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {

        CustomUserDetails customUserDetails = (CustomUserDetails) authentication.getPrincipal();

        Long userId = customUserDetails.getUserId();
        String username = customUserDetails.getUsername();
        String role = authentication.getAuthorities().iterator().next().getAuthority();

        userService.updateLastLoginAt(userId);

        String accessToken = jwtUtil.createAccessToken(username, role);

        UserSignInResponse userSignInResponse = new UserSignInResponse(accessToken, userId);
        ApiResponse<UserSignInResponse> finalResponse = new ApiResponse<>(true, userSignInResponse, "성공");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String json = objectMapper.writeValueAsString(finalResponse);
        response.getWriter().write(json);
        response.getWriter().flush();
    }

}

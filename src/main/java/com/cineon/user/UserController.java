package com.cineon.user;

import com.cineon.auth.CustomUserDetails;
import com.cineon.auth.JwtCookieService;
import com.cineon.response.ApiResponse;
import com.cineon.user.dto.request.UserCreateRequest;
import com.cineon.user.dto.request.UserUpdatePasswordRequest;
import com.cineon.user.dto.request.UserUpdateProfileRequest;
import com.cineon.user.dto.response.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequiredArgsConstructor
class UserController {
    private final UserService userService;
    private final JwtCookieService jwtCookieService;

    @ResponseStatus(value = HttpStatus.CREATED)
    @PostMapping("/sign-up")
    public ApiResponse<Void> signUp(
        @Valid @ModelAttribute UserCreateRequest request){
        userService.createUser(request);
        return ApiResponse.success(null, "회원가입에 성공했습니다.");
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletResponse response){
        jwtCookieService.deleteAccessToken(response);
        return ApiResponse.success(null, "로그아웃에 성공했습니다.");
    }

    @GetMapping("/users/me")
    public ApiResponse<UserResponse> getUser(@AuthenticationPrincipal CustomUserDetails userDetails){
        Long userId = userDetails.getUserId();
        return ApiResponse.success(userService.getUser(userId));
    }

    @PatchMapping("/users/me/profile")
    public ApiResponse<UserResponse> updateUserProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute UserUpdateProfileRequest request){
        Long userId = userDetails.getUserId();
        return ApiResponse.success(userService.updateProfile(userId, request));
    }

    @PatchMapping("/users/me/password")
    public ApiResponse<Void> updateUserPassword(@AuthenticationPrincipal CustomUserDetails userDetails,  @Valid @RequestBody UserUpdatePasswordRequest request){
        Long userId = userDetails.getUserId();
        userService.updatePassword(userId, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("users/me")
    public ApiResponse<Void> deleteUser(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            HttpServletResponse response
    ) {
        Long userId = userDetails.getUserId();
        userService.deleteUser(userId);
        jwtCookieService.deleteAccessToken(response);
        return ApiResponse.success(null, "탈퇴에 성공했습니다.");
    }

}

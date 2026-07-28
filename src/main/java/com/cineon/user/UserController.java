package com.cineon.user;

import com.cineon.auth.CustomUserDetails;
import com.cineon.response.ApiResponse;
import com.cineon.user.dto.request.UserCreateRequest;
import com.cineon.user.dto.request.UserUpdatePasswordRequest;
import com.cineon.user.dto.request.UserUpdateProfileRequest;
import com.cineon.user.dto.request.UserWithdrawRequest;
import com.cineon.user.dto.response.UserIdResponse;
import com.cineon.user.dto.response.UserProfileResponse;
import com.cineon.user.dto.response.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
class UserController {
    private final UserService userService;

    @ResponseStatus(value = HttpStatus.CREATED)
    @PostMapping("/sign-up")
    public ApiResponse<UserIdResponse> signUp(
            @Valid @ModelAttribute UserCreateRequest request){
        return ApiResponse.success(userService.createUser(request));
    }

    @PostMapping("/logout")
    public ApiResponse<String> logout(){
        return ApiResponse.success("/login");
    }

    @GetMapping("/users/me")
    public ApiResponse<UserResponse> getUser(@AuthenticationPrincipal CustomUserDetails userDetails){
        Long userId = userDetails.getUserId();
        return ApiResponse.success(userService.getUser(userId));
    }

    @PatchMapping("/users/me/profile")
    public ApiResponse<UserProfileResponse> updateUserProfile(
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

    @PatchMapping("users/me/withdraw")
    public ApiResponse<String> requestWithdraw(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UserWithdrawRequest request
    ) {
        Long userId = userDetails.getUserId();
        userService.requestWithdraw(userId, request);
        return ApiResponse.success("탈퇴 요청이 완료되었습니다.");
    }

    @PatchMapping("users/me/withdraw-cancel")
    public ApiResponse<String> cancelWithdraw(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUserId();
        userService.cancelWithdraw(userId);
        return ApiResponse.success("탈퇴 요청이 취소되었습니다. 복귀를 환영합니다.");
    }
}

package com.cineon.user;

import com.cineon.enums.UserStatus;
import com.cineon.review.like.ReviewLikeRepository;
import com.cineon.user.dto.request.UserCreateRequest;
import com.cineon.user.dto.request.UserUpdatePasswordRequest;
import com.cineon.user.dto.request.UserUpdateProfileRequest;
import com.cineon.user.exception.*;
import com.cineon.user.image.ProfileImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static com.cineon.support.TestFixtures.user;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock ProfileImageStorage imageStorage;
    @Mock ReviewLikeRepository reviewLikeRepository;
    UserService service;

    @BeforeEach void setUp() {
        service = new UserService(userRepository, passwordEncoder, imageStorage, reviewLikeRepository);
    }

    @Test @DisplayName("존재하는 사용자를 ID로 조회한다")
    void findById() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        assertThat(service.findById(1L)).isSameAs(user);
    }

    @Test @DisplayName("사용자가 없으면 예외가 발생한다")
    void findByIdNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(UserNotFoundException.class);
    }

    @Test @DisplayName("회원가입 시 비밀번호를 암호화하고 이미지를 업로드한다")
    void createUser() {
        MockMultipartFile image = new MockMultipartFile("profile", "a.png", "image/png", new byte[]{1});
        UserCreateRequest request = new UserCreateRequest("a@b.com", "Password1!", "Password1!", "nick", image);
        when(passwordEncoder.encode("Password1!")).thenReturn("encoded");
        when(imageStorage.upload(image)).thenReturn("key");

        service.createUser(request);

        verify(userRepository).save(argThat(saved ->
                saved.getEmail().equals("a@b.com") && saved.getPassword().equals("encoded")
                        && saved.getProfileImage().equals("key") && saved.getStatus() == UserStatus.ACTIVE));
    }

    @Test @DisplayName("중복 이메일, 중복 닉네임, 비밀번호 불일치를 각각 거절한다")
    void createUserValidation() {
        UserCreateRequest request = new UserCreateRequest("a@b.com", "pw", "other", "nick", null);
        when(userRepository.existsByEmail("a@b.com")).thenReturn(true);
        assertThatThrownBy(() -> service.createUser(request)).isInstanceOf(DuplicateEmailException.class);

        reset(userRepository);
        when(userRepository.existsByNickname("nick")).thenReturn(true);
        assertThatThrownBy(() -> service.createUser(request)).isInstanceOf(DuplicateNicknameException.class);

        reset(userRepository);
        assertThatThrownBy(() -> service.createUser(request)).isInstanceOf(AuthPasswordMismatchException.class);
        verify(userRepository, never()).save(any());
    }

    @Test @DisplayName("프로필 이미지 교체 시 새 이미지를 올리고 기존 이미지를 삭제한다")
    void updateProfile() {
        User user = user(1);
        user.changeProfileImage("old-key");
        MockMultipartFile image = new MockMultipartFile("profile", "new.png", "image/png", new byte[]{1});
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(imageStorage.upload(image)).thenReturn("new-key");
        when(imageStorage.getUrl("new-key")).thenReturn("https://image/new");

        var result = service.updateProfile(1L, new UserUpdateProfileRequest("new-name", image));

        assertThat(user.getNickname()).isEqualTo("new-name");
        assertThat(user.getProfileImage()).isEqualTo("new-key");
        assertThat(result.profileImage()).isEqualTo("https://image/new");
        verify(imageStorage).delete("old-key");
    }

    @Test @DisplayName("다른 사용자가 쓰는 닉네임으로 변경할 수 없다")
    void updateProfileDuplicateNickname() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByNickname("duplicate")).thenReturn(true);
        assertThatThrownBy(() -> service.updateProfile(1L, new UserUpdateProfileRequest("duplicate", null)))
                .isInstanceOf(DuplicateNicknameException.class);
    }

    @Test @DisplayName("비밀번호 확인이 일치하면 암호화된 비밀번호로 변경한다")
    void updatePassword() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("new-encoded");
        service.updatePassword(1L, new UserUpdatePasswordRequest("new-password", "new-password"));
        assertThat(user.getPassword()).isEqualTo("new-encoded");
    }

    @Test @DisplayName("비밀번호 확인이 일치하지 않으면 암호화하거나 변경하지 않는다")
    void updatePasswordMismatch() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.updatePassword(1L,
                new UserUpdatePasswordRequest("new-password", "different")))
                .isInstanceOf(AuthPasswordMismatchException.class);
        verifyNoInteractions(passwordEncoder);
        assertThat(user.getPassword()).isEqualTo("encoded-password");
    }

    @Test @DisplayName("이미지 없는 회원가입은 이미지 저장소를 호출하지 않는다")
    void createUserWithoutImage() {
        UserCreateRequest request = new UserCreateRequest("a@b.com", "Password1!", "Password1!", "nick", null);
        when(passwordEncoder.encode("Password1!")).thenReturn("encoded");
        service.createUser(request);
        verify(imageStorage, never()).upload(any());
        verify(userRepository).save(any(User.class));
    }

    @Test @DisplayName("빈 프로필 파일은 회원가입 시 업로드하지 않는다")
    void createUserWithEmptyImage() {
        MockMultipartFile emptyImage = new MockMultipartFile("profile", "", "image/png", new byte[0]);
        UserCreateRequest request = new UserCreateRequest(
                "a@b.com", "Password1!", "Password1!", "nick", emptyImage);
        when(passwordEncoder.encode("Password1!")).thenReturn("encoded");
        service.createUser(request);
        verify(imageStorage, never()).upload(any());
    }

    @Test @DisplayName("기존 닉네임을 유지하면 중복 조회 없이 프로필을 갱신한다")
    void updateProfileWithSameNickname() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        service.updateProfile(1L, new UserUpdateProfileRequest(user.getNickname(), null));
        verify(userRepository, never()).existsByNickname(anyString());
        verify(imageStorage).getUrl(null);
    }

    @Test @DisplayName("빈 프로필 파일은 수정 시 업로드하지 않는다")
    void updateProfileWithEmptyImage() {
        User user = user(1);
        MockMultipartFile emptyImage = new MockMultipartFile("profile", "", "image/png", new byte[0]);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        service.updateProfile(1L, new UserUpdateProfileRequest(user.getNickname(), emptyImage));
        verify(imageStorage, never()).upload(any());
    }

    @Test @DisplayName("기존 이미지가 없으면 새 이미지만 업로드한다")
    void updateProfileWithoutOldImage() {
        User user = user(1);
        MockMultipartFile image = new MockMultipartFile("profile", "new.png", "image/png", new byte[]{1});
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(imageStorage.upload(image)).thenReturn("new-key");
        service.updateProfile(1L, new UserUpdateProfileRequest("new-name", image));
        verify(imageStorage, never()).delete(anyString());
        assertThat(user.getProfileImage()).isEqualTo("new-key");
    }

    @Test @DisplayName("회원 탈퇴 시 좋아요와 이미지를 정리하고 사용자를 익명화한다")
    void deleteUser() {
        User user = user(1);
        user.changeProfileImage("key");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        service.deleteUser(1L);
        verify(reviewLikeRepository).deleteAllByUserId(1L);
        verify(imageStorage).delete("key");
        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getProfileImage()).isNull();
    }

    @Test @DisplayName("프로필 이미지가 없는 회원 탈퇴는 이미지 저장소를 호출하지 않는다")
    void deleteUserWithoutImage() {
        User user = user(1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        service.deleteUser(1L);
        verify(reviewLikeRepository).deleteAllByUserId(1L);
        verifyNoInteractions(imageStorage);
        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
    }
}

package com.cineon.user;

import com.cineon.enums.UserStatus;
import com.cineon.review.like.ReviewLikeRepository;
import com.cineon.user.dto.request.UserCreateRequest;
import com.cineon.user.dto.request.UserUpdatePasswordRequest;
import com.cineon.user.dto.request.UserUpdateProfileRequest;
import com.cineon.user.dto.response.UserResponse;
import com.cineon.user.exception.*;
import com.cineon.user.image.ProfileImageStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileImageStorage profileImageStorage;
    private final ReviewLikeRepository reviewLikeRepository;

    public User findById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public void updateLastLoginAt(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        user.updateLastLoginAt();
    }

    @Transactional
    public void createUser(UserCreateRequest request) {
        if(userRepository.existsByEmail(request.email())){
            throw new DuplicateEmailException();
        } else if(userRepository.existsByNickname(request.nickname())){
            throw new DuplicateNicknameException();
        } else if(!request.password().equals(request.passwordConfirm())){
            throw new AuthPasswordMismatchException();
        }

        String encodedPassword = passwordEncoder.encode(request.password());

        User user = User.builder()
                .email(request.email())
                .nickname(request.nickname())
                .password(encodedPassword)
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build();

        if (request.profileImage() != null && !request.profileImage().isEmpty()) {
            String imageKey = profileImageStorage.upload(request.profileImage());
            user.changeProfileImage(imageKey);
        }

        userRepository.save(user);
    }

    public UserResponse getUser(Long userId) {
        User user = findById(userId);

        String profileImage = profileImageStorage.getUrl(user.getProfileImage());

        return UserResponse.from(user, profileImage);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UserUpdateProfileRequest request) {
        User user = findById(userId);

        if (!Objects.equals(user.getNickname(), request.nickname()) && userRepository.existsByNickname(request.nickname())) {
            throw new DuplicateNicknameException();
        }

        if (request.profileImage() != null && !request.profileImage().isEmpty()) {
            String oldImageKey = user.getProfileImage();
            String newImageKey =
                    profileImageStorage.upload(request.profileImage());

            user.changeProfileImage(newImageKey);

            if (oldImageKey != null) {
                profileImageStorage.delete(oldImageKey);
            }
        }

        user.changeNickname(request.nickname());

        String profileImage =
                profileImageStorage.getUrl(user.getProfileImage());

        return UserResponse.from(user, profileImage);
    }

    @Transactional
    public void updatePassword(Long userId, UserUpdatePasswordRequest request){
        User user = findById(userId);

        if(!request.password().equals(request.passwordConfirm())){
            throw new AuthPasswordMismatchException();
        }
        String encodedPassword = passwordEncoder.encode(request.password());

        user.changePassword(encodedPassword);
    }

    @Transactional
    public void deleteUser(Long id){
        User user = findById(id);

        reviewLikeRepository.deleteAllByUserId(id);

        if (user.getProfileImage() != null) {
            profileImageStorage.delete(user.getProfileImage());
            user.deleteProfileImage();
        }

        user.deleteUser();
    }
}

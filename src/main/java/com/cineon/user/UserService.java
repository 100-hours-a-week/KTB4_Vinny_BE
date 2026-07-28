package com.cineon.user;

import com.cineon.enums.UserStatus;
import com.cineon.user.dto.request.UserCreateRequest;
import com.cineon.user.dto.request.UserUpdatePasswordRequest;
import com.cineon.user.dto.request.UserUpdateProfileRequest;
import com.cineon.user.dto.request.UserWithdrawRequest;
import com.cineon.user.dto.response.UserIdResponse;
import com.cineon.user.dto.response.UserProfileResponse;
import com.cineon.user.dto.response.UserResponse;
import com.cineon.user.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private static final String DEFAULT_PROFILE_IMAGE_URL = "https://github.com/user-attachments/assets/1668d816-f8d3-483f-80aa-3b960176c557";
    private final String uploadDir = System.getProperty("user.home") + java.io.File.separator + "uploads" + java.io.File.separator;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User findById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public void updateLastLoginAt(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        user.updateLastLoginAt();
    }

    public User getReferenceById(Long userId) {
        return userRepository.getReferenceById(userId);
    }

    @Transactional
    public UserIdResponse createUser(UserCreateRequest request) {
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

        String profileImageUrl = uploadProfileImageUrl(request.profileImageUrl());
        user.changeProfileImageUrl(profileImageUrl);

        User savedUser = userRepository.save(user);

        return new UserIdResponse(savedUser.getId());
    }

    public UserResponse getUser(Long userId) {
        User user = findById(userId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UserUpdateProfileRequest request) {
        User user = findById(userId);

        if (!Objects.equals(user.getNickname(), request.nickname()) && userRepository.existsByNickname(request.nickname())) {
            throw new DuplicateNicknameException();
        }

        if (request.profileImageUrl() != null && !request.profileImageUrl().isEmpty()) {
            String oldImageUrl = user.getProfileImageUrl();
            if (oldImageUrl != null && !oldImageUrl.equals(DEFAULT_PROFILE_IMAGE_URL)) {
                deletePhysicalFile(oldImageUrl);
            }

            String newImageUrl = uploadProfileImageUrl(request.profileImageUrl());
            user.changeProfileImageUrl(newImageUrl);
        }

        user.changeNickname(request.nickname());

        return UserProfileResponse.from(user);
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
    public void requestWithdraw(Long id, UserWithdrawRequest request){
        User user = findById(id);
        user.withdrawUser();
    }

    @Transactional
    public void cancelWithdraw(Long id){
        User user = findById(id);
        if(user.getStatus() != UserStatus.WITHDRAW_PENDING){
            throw new UserNotWithdrawException();
        }
        user.cancelWithdrawUser();
    }

    private String uploadProfileImageUrl(MultipartFile file){
        if(file == null || file.isEmpty()){
            return DEFAULT_PROFILE_IMAGE_URL;
        }

        File folder = new File(uploadDir);
        if(!folder.exists()){
            folder.mkdirs();
        }

        try {
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf('.'));
            String fileName = UUID.randomUUID().toString() + extension;

            File targetFile = new File(uploadDir + fileName);
            file.transferTo(targetFile);

            return "/images/" + fileName;
        } catch (IOException e) {
            throw new ProfileImageUrlException();
        }
    }

    private void deletePhysicalFile(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) return;

        String filename = imageUrl.replace("/images/", "");
        File fileToDelete = new File(uploadDir + filename);

        if (fileToDelete.exists()) {
            fileToDelete.delete();
        }
    }
}

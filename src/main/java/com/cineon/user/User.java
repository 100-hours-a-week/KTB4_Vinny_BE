package com.cineon.user;

import com.cineon.enums.UserStatus;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "UQ_USERS_EMAIL", columnNames = {"email"}),
                @UniqueConstraint(name = "UQ_USERS_NICKNAME", columnNames = {"nickname"})
        }
)
@Getter
@EntityListeners(AuditingEntityListener.class)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(nullable = false, length = 128)
    private String password;

    @Column(nullable = false, length = 20, unique = true)
    private String nickname;

    private String profileImageUrl;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime lastLoginAt;

    private LocalDateTime deleteScheduledAt;

    private String withdrawReasonDetail;

    @Enumerated(EnumType.STRING)
    private UserRole role;

    protected User() {}

    @Builder
    public User(String email, String password, String nickname, String profileImageUrl, UserStatus status, UserRole role) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.status = status;
        this.role = role;
    }

    public void updateLastLoginAt() {
        this.lastLoginAt = LocalDateTime.now();
    }

    public void changePassword(String password) {
        this.password = password;
    }

    public void changeNickname(String nickname) {
        this.nickname = nickname;
    }

    public void changeProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public void deleteProfileImageUrl(){
        this.profileImageUrl = null;
    }

    public void updateSleeperStatus() {
        this.status = UserStatus.SLEEPER;
    }

    public void withdrawUser() {
        this.status = UserStatus.WITHDRAW_PENDING;
    }

    public void cancelWithdrawUser() {
        this.status = UserStatus.ACTIVE;
        this.deleteScheduledAt = null;
    }
}
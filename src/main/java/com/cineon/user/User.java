package com.cineon.user;

import com.cineon.enums.UserStatus;
import com.cineon.review.Review;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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

    private String profileImage;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime lastLoginAt;

    private LocalDateTime deletedAt;

    @Enumerated(EnumType.STRING)
    private UserRole role;

    @OneToMany(mappedBy = "user")
    private List<Review> reviews = new ArrayList<>();

    protected User() {}

    @Builder
    public User(String email, String password, String nickname, String profileImage, UserStatus status, UserRole role) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
        this.profileImage = profileImage;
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

    public void changeProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public void deleteProfileImage(){
        this.profileImage = null;
    }

    public void deleteUser() {
        String deletedIdentifier = Long.toString(this.id, 36);
        this.email = "deleted+" + deletedIdentifier + "@cineon.invalid";
        this.nickname = "탈퇴_" + deletedIdentifier;
        this.status = UserStatus.DELETED;
        this.deletedAt = LocalDateTime.now();
    }
}

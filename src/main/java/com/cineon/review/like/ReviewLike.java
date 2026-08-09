package com.cineon.review.like;

import com.cineon.review.Review;
import com.cineon.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "review_likes",
        uniqueConstraints = @UniqueConstraint(
                name = "UQ_REVIEW_LIKES_USER_REVIEW",
                columnNames = {"user_id", "review_id"}
        )
)
@Getter
@EntityListeners(AuditingEntityListener.class)
public class ReviewLike {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_like_id", nullable = false, updatable = false)
    private Long id;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    protected ReviewLike() {}

    public ReviewLike(User user, Review review) {
        this.user = user;
        this.review = review;
    }
}

package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import com.cineon.movie.Movie;
import com.cineon.user.User;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "reviews",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UQ_REVIEWS_USER_MOVIE",
                        columnNames = {"user_id", "movie_id"}
                )
        }
)
@Getter
@EntityListeners(AuditingEntityListener.class)
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id", nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(nullable = false)
    private int rating;

    @Convert(converter = ReviewStatus.ConverterImpl.class)
    @Column(nullable = false)
    private ReviewStatus status;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    protected Review() {}

    @Builder
    public Review(
            String content,
            int rating,
            ReviewStatus status,
            User user,
            Movie movie
    ) {
        this.content = content;
        this.rating = rating;
        this.status = status;
        this.user = user;
        this.movie = movie;
    }

    public void update(String content, int rating) {
        this.content = content;
        this.rating = rating;
    }

    public void delete() {
        this.status = ReviewStatus.DELETED;
        this.deletedAt = LocalDateTime.now();
    }

    public void restore(String content, int rating) {
        this.content = content;
        this.rating = rating;
        this.status = ReviewStatus.ACTIVE;
        this.deletedAt = null;
    }
}

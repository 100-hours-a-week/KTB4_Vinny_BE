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
@Getter
@EntityListeners(AuditingEntityListener.class)
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id", nullable = false, updatable = false)
    private Long id;

    private String content;

    private int rating;

    @Enumerated(EnumType.STRING)
    private ReviewStatus status;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime deletedAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_id")
    private Movie movie;

    protected Review() {}

    @Builder
    public Review(String content, Integer rating) {
        this.content = content;
        this.rating = rating;
    }

    public void changeContent(String content){
        this.content = content;
    }

    public void changeRating(Integer rating){
        this.rating = rating;
    }
}

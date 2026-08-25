package com.cineon.movie;

import com.cineon.review.Review;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "movies",
        uniqueConstraints = {
                @UniqueConstraint(name = "UQ_MOVIES_TMDB_MOVIE_ID", columnNames = {"tmdb_movie_id"})
        }
)
@Getter
@EntityListeners(AuditingEntityListener.class)
public class Movie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movie_id", nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long tmdbMovieId;

    @Column(nullable = false)
    private String title;

    private String originalTitle;

    @Lob
    private String overview;

    private String posterPath;

    private String backdropPath;

    private LocalDate releaseDate;

    private int runtime;

    private double tmdbRating;

    private String genres;

    private int reviewCount;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "movie")
    private List<Review> reviews = new ArrayList<>();

    protected Movie() {}

    @Builder
    public Movie(
            Long tmdbMovieId,
            String title,
            String originalTitle,
            String overview,
            String posterPath,
            String backdropPath,
            LocalDate releaseDate,
            int runtime,
            double tmdbRating,
            String genres
    ) {
        this.tmdbMovieId = tmdbMovieId;
        this.title = title;
        this.originalTitle = originalTitle;
        this.overview = overview;
        this.posterPath = posterPath;
        this.backdropPath = backdropPath;
        this.releaseDate = releaseDate;
        this.runtime = runtime;
        this.tmdbRating = tmdbRating;
        this.genres = genres;
    }

    public void increaseReviewCount() {
        this.reviewCount++;
    }

    public void decreaseReviewCount() {
        if (this.reviewCount > 0) {
            this.reviewCount--;
        }
    }
}

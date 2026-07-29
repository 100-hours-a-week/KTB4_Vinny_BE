package com.cineon.movie;

import com.cineon.review.Review;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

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

    private String tmdbMovieId;

    private String title;

    private String originalTitle;

    private String overview;

    private String posterPath;

    private String backdropPath;

    private LocalDateTime releaseDate;

    private int runtime;

    private String genres;

    private int reviewCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "movie")
    private List<Review> reviews = new ArrayList<>();

    protected Movie() {}
}
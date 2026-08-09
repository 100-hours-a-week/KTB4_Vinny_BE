package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByUserIdAndMovieId(Long userId, Long movieId);

    Optional<Review> findByIdAndStatus(Long reviewId, ReviewStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findWithLockByIdAndMovieTmdbMovieIdAndStatus(
            Long reviewId,
            Long tmdbMovieId,
            ReviewStatus status
    );

    @EntityGraph(attributePaths = "user")
    Optional<Review> findByUserIdAndMovieIdAndStatus(
            Long userId,
            Long movieId,
            ReviewStatus status
    );

    long countByMovieIdAndStatus(Long movieId, ReviewStatus status);

    @EntityGraph(attributePaths = "user")
    List<Review> findByMovieIdAndStatusOrderByIdDesc(
            Long movieId,
            ReviewStatus status
    );

    @EntityGraph(attributePaths = "user")
    List<Review> findByMovieIdAndStatusAndUserIdNotOrderByIdDesc(
            Long movieId,
            ReviewStatus status,
            Long userId
    );

    @Query("""
    SELECT AVG(r.rating)
    FROM Review r
    WHERE r.movie.id = :movieId
      AND r.status = :status
    """)
    Optional<Double> findAverageRatingByMovieIdAndStatus(
            @Param("movieId") Long movieId,
            @Param("status") ReviewStatus status
    );
}

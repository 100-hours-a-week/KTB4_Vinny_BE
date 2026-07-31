package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByUserIdAndMovieId(Long userId, Long movieId);

    Optional<Review> findByIdAndStatus(Long reviewId, ReviewStatus status);

    Optional<Review> findByUserIdAndMovieIdAndStatus(
            Long userId,
            Long movieId,
            ReviewStatus status
    );

    long countByMovieIdAndStatus(Long movieId, ReviewStatus status);

    List<Review> findByMovieIdAndStatusOrderByIdDesc(
            Long movieId,
            ReviewStatus status
    );

    List<Review> findByMovieIdAndStatusAndUserIdNotOrderByIdDesc(
            Long movieId,
            ReviewStatus status,
            Long userId
    );
}

package com.cineon.review.like;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface ReviewLikeRepository extends JpaRepository<ReviewLike, Long> {
    interface LikeCount {
        Long getReviewId();

        long getLikeCount();
    }

    boolean existsByUserIdAndReviewId(Long userId, Long reviewId);

    void deleteByUserIdAndReviewId(Long userId, Long reviewId);

    void deleteAllByReviewId(Long reviewId);

    void deleteAllByUserId(Long userId);

    long countByReviewId(Long reviewId);

    @Query("""
        SELECT rl.review.id
        FROM ReviewLike rl
        WHERE rl.user.id = :userId
          AND rl.review.id IN :reviewIds
        """)
    Set<Long> findLikedReviewIds(
            @Param("userId") Long userId,
            @Param("reviewIds") Collection<Long> reviewIds
    );

    @Query("""
        SELECT rl.review.id AS reviewId, COUNT(rl.id) AS likeCount
        FROM ReviewLike rl
        WHERE rl.review.id IN :reviewIds
        GROUP BY rl.review.id
        """)
    List<LikeCount> countLikesByReviewIds(
            @Param("reviewIds") Collection<Long> reviewIds
    );
}

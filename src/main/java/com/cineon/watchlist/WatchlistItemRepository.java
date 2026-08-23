package com.cineon.watchlist;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, Long> {
    @EntityGraph(attributePaths = "movie")
    Page<WatchlistItem> findAllByWatchlistIdOrderByCreatedAtDescIdDesc(
            Long watchlistId,
            Pageable pageable
    );

    boolean existsByWatchlistIdAndMovieId(Long watchlistId, Long movieId);

    long deleteByWatchlistIdAndMovieTmdbMovieId(Long watchlistId, Long tmdbMovieId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from WatchlistItem wi where wi.watchlist.id = :watchlistId")
    int deleteAllByWatchlistId(Long watchlistId);
}

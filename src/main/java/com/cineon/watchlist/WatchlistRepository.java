package com.cineon.watchlist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {
    List<Watchlist> findAllByUserIdOrderByCreatedAtAscIdAsc(Long userId);

    Optional<Watchlist> findByIdAndUserId(Long watchlistId, Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long watchlistId);

    @Query("""
            select w
            from Watchlist w
            where w.user.id = :userId
              and exists (
                  select wi.id
                  from WatchlistItem wi
                  where wi.watchlist = w
                    and wi.movie.tmdbMovieId = :tmdbMovieId
              )
            order by w.createdAt asc, w.id asc
            """)
    List<Watchlist> findAllContainingMovie(Long userId, Long tmdbMovieId);
}

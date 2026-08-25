package com.cineon.watchlist;

import com.cineon.movie.Movie;
import com.cineon.movie.MovieService;
import com.cineon.movie.dto.response.MovieCardResponse;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.exception.UserNotFoundException;
import com.cineon.watchlist.dto.response.WatchlistMovieListResponse;
import com.cineon.watchlist.dto.response.WatchlistListResponse;
import com.cineon.watchlist.dto.response.WatchlistResponse;
import com.cineon.watchlist.exception.DuplicateWatchlistItemException;
import com.cineon.watchlist.exception.DuplicateWatchlistNameException;
import com.cineon.watchlist.exception.WatchlistBadRequestException;
import com.cineon.watchlist.exception.WatchlistItemNotFoundException;
import com.cineon.watchlist.exception.WatchlistNotFoundException;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WatchlistService {
    private static final int MAX_LIMIT = 40;

    private final UserRepository userRepository;
    private final WatchlistRepository watchlistRepository;
    private final WatchlistItemRepository watchlistItemRepository;
    private final MovieService movieService;

    public WatchlistListResponse getWatchlists(Long userId) {
        List<WatchlistResponse> watchlists =
                watchlistRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(userId).stream()
                .map(WatchlistResponse::from)
                .toList();

        return new WatchlistListResponse(watchlists);
    }

    @Transactional
    public WatchlistResponse createWatchlist(Long userId, String requestedName) {
        String name = normalizeName(requestedName);
        User user = userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);

        validateUniqueName(userId, name, null);

        try {
            return WatchlistResponse.from(
                    watchlistRepository.saveAndFlush(new Watchlist(user, name))
            );
        } catch (DataIntegrityViolationException exception) {
            if (isConstraintViolation(exception, "UQ_WATCHLISTS_USER_NAME")) {
                throw new DuplicateWatchlistNameException();
            }
            throw exception;
        }
    }

    @Transactional
    public WatchlistResponse renameWatchlist(Long userId, Long watchlistId, String requestedName) {
        String name = normalizeName(requestedName);
        Watchlist watchlist = findOwnedWatchlist(userId, watchlistId);
        validateUniqueName(userId, name, watchlistId);
        watchlist.rename(name);

        try {
            watchlistRepository.flush();
            return WatchlistResponse.from(watchlist);
        } catch (DataIntegrityViolationException exception) {
            if (isConstraintViolation(exception, "UQ_WATCHLISTS_USER_NAME")) {
                throw new DuplicateWatchlistNameException();
            }
            throw exception;
        }
    }

    @Transactional
    public void deleteWatchlist(Long userId, Long watchlistId) {
        Watchlist watchlist = findOwnedWatchlist(userId, watchlistId);
        watchlistItemRepository.deleteAllByWatchlistId(watchlist.getId());
        watchlistRepository.delete(watchlist);
    }

    public WatchlistMovieListResponse getMovies(
            Long userId,
            Long watchlistId,
            int page,
            int limit
    ) {
        validatePagination(page, limit);
        Watchlist watchlist = findOwnedWatchlist(userId, watchlistId);
        Page<WatchlistItem> itemPage =
                watchlistItemRepository.findAllByWatchlistIdOrderByCreatedAtDescIdDesc(
                        watchlist.getId(),
                        PageRequest.of(page - 1, limit)
                );

        List<MovieCardResponse> movies = itemPage.getContent().stream()
                .map(WatchlistItem::getMovie)
                .map(MovieCardResponse::from)
                .toList();

        return new WatchlistMovieListResponse(
                movies,
                page,
                itemPage.hasNext() ? page + 1 : null,
                itemPage.hasNext(),
                itemPage.getTotalElements()
        );
    }

    @Transactional
    public MovieCardResponse addMovie(Long userId, Long watchlistId, Long tmdbMovieId) {
        Watchlist watchlist = findOwnedWatchlist(userId, watchlistId);
        Movie movie = movieService.findOrCreate(tmdbMovieId);

        if (watchlistItemRepository.existsByWatchlistIdAndMovieId(watchlistId, movie.getId())) {
            throw new DuplicateWatchlistItemException();
        }

        try {
            WatchlistItem item = watchlistItemRepository.saveAndFlush(new WatchlistItem(watchlist, movie));
            return MovieCardResponse.from(item.getMovie());
        } catch (DataIntegrityViolationException exception) {
            if (isConstraintViolation(exception, "UQ_WATCHLIST_ITEMS_WATCHLIST_MOVIE")) {
                throw new DuplicateWatchlistItemException();
            }
            throw exception;
        }
    }

    @Transactional
    public void removeMovie(Long userId, Long watchlistId, Long tmdbMovieId) {
        Watchlist watchlist = findOwnedWatchlist(userId, watchlistId);
        long deletedCount = watchlistItemRepository.deleteByWatchlistIdAndMovieTmdbMovieId(
                watchlist.getId(),
                tmdbMovieId
        );
        if (deletedCount == 0) {
            throw new WatchlistItemNotFoundException();
        }
    }

    private Watchlist findOwnedWatchlist(Long userId, Long watchlistId) {
        if (watchlistId == null || watchlistId < 1) {
            throw new WatchlistBadRequestException();
        }
        return watchlistRepository.findByIdAndUserId(watchlistId, userId)
                .orElseThrow(WatchlistNotFoundException::new);
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new WatchlistBadRequestException();
        }
        String normalizedName = name.trim();
        if (normalizedName.length() > 50) {
            throw new WatchlistBadRequestException();
        }
        return normalizedName;
    }

    private void validatePagination(int page, int limit) {
        if (page < 1 || limit < 1 || limit > MAX_LIMIT) {
            throw new WatchlistBadRequestException();
        }
    }

    private void validateUniqueName(Long userId, String name, Long excludedWatchlistId) {
        boolean exists = excludedWatchlistId == null
                ? watchlistRepository.existsByUserIdAndNameIgnoreCase(userId, name)
                : watchlistRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, excludedWatchlistId);
        if (exists) {
            throw new DuplicateWatchlistNameException();
        }
    }

    private boolean isConstraintViolation(
            DataIntegrityViolationException exception,
            String expectedConstraintName
    ) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException constraintViolation) {
                String constraintName = constraintViolation.getConstraintName();
                return constraintName != null
                        && constraintName.toUpperCase(Locale.ROOT).contains(expectedConstraintName);
            }
            cause = cause.getCause();
        }
        return false;
    }

}

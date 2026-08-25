package com.cineon.movie;

import com.cineon.enums.ReviewStatus;
import com.cineon.movie.dto.response.FeaturedMovieResponse;
import com.cineon.movie.dto.response.MovieCardResponse;
import com.cineon.movie.dto.response.MovieDetailResponse;
import com.cineon.movie.dto.response.MovieListResponse;
import com.cineon.movie.dto.response.MovieWatchlistResponse;
import com.cineon.movie.exception.MovieBadRequestException;
import com.cineon.movie.tmdb.TmdbClient;
import com.cineon.movie.tmdb.dto.TmdbGenre;
import com.cineon.movie.tmdb.dto.TmdbMovieDetail;
import com.cineon.movie.tmdb.dto.TmdbMoviePage;
import com.cineon.movie.tmdb.dto.TmdbMovieSummary;
import com.cineon.review.ReviewRepository;
import com.cineon.watchlist.WatchlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovieService {
    private static final int TMDB_PAGE_SIZE = 20;
    private static final int MAX_LIMIT = 40;

    private final TmdbClient tmdbClient;
    private final MovieRepository movieRepository;
    private final ReviewRepository reviewRepository;
    private final WatchlistRepository watchlistRepository;

    public MovieListResponse<FeaturedMovieResponse> getFeaturedMovies(int limit) {
        validatePreviewLimit(limit);
        return MovieListResponse.preview(
                safeResults(tmdbClient.getNowPlayingMovies(1).results()).stream()
                        .limit(limit)
                        .map(FeaturedMovieResponse::from)
                        .toList()
        );
    }

    public MovieListResponse<MovieCardResponse> getPopularMovies(int limit) {
        validatePreviewLimit(limit);
        return MovieListResponse.preview(toCardResponses(
                tmdbClient.getPopularMovies(1).results(), limit
        ));
    }

    public MovieListResponse<MovieCardResponse> getMovies(int page, int limit) {
        validatePagination(page, limit);

        return getPaginatedMovies(page, limit, tmdbClient::getPopularMovies);
    }

    public MovieListResponse<MovieCardResponse> searchMovies(String query, int page, int limit) {
        validatePagination(page, limit);
        if (query == null || query.isBlank()) {
            throw new MovieBadRequestException();
        }

        String normalizedQuery = query.trim();
        return getPaginatedMovies(
                page,
                limit,
                tmdbPage -> tmdbClient.searchMovies(normalizedQuery, tmdbPage)
        );
    }

    private MovieListResponse<MovieCardResponse> getPaginatedMovies(
            int page,
            int limit,
            IntFunction<TmdbMoviePage> pageFetcher
    ) {

        long startIndex = (long) (page - 1) * limit;
        int tmdbPage = (int) (startIndex / TMDB_PAGE_SIZE) + 1;
        int firstPageOffset = (int) (startIndex % TMDB_PAGE_SIZE);
        List<TmdbMovieSummary> collected = new ArrayList<>(limit);

        TmdbMoviePage currentPage = pageFetcher.apply(tmdbPage);
        int totalResults = currentPage.totalResults();
        int totalPages = currentPage.totalPages();
        int offset = firstPageOffset;

        while (collected.size() < limit && tmdbPage <= totalPages) {
            List<TmdbMovieSummary> results = safeResults(currentPage.results());
            for (int index = offset; index < results.size() && collected.size() < limit; index++) {
                collected.add(results.get(index));
            }

            tmdbPage++;
            offset = 0;
            if (collected.size() < limit && tmdbPage <= totalPages) {
                currentPage = pageFetcher.apply(tmdbPage);
            }
        }

        boolean hasNext = startIndex + collected.size() < totalResults;
        return new MovieListResponse<>(
                collected.stream()
                        .map(MovieCardResponse::from)
                        .toList(),
                page,
                hasNext ? page + 1 : null,
                hasNext
        );
    }

    public MovieDetailResponse getMovieDetail(Long tmdbMovieId, Long userId) {
        validateTmdbMovieId(tmdbMovieId);

        TmdbMovieDetail detail =
                tmdbClient.getMovieDetail(tmdbMovieId);

        Optional<Movie> movieOptional =
                movieRepository.findByTmdbMovieId(tmdbMovieId);

        double cineonRating = movieOptional
                .map(movie -> reviewRepository
                        .findAverageRatingByMovieIdAndStatus(
                                movie.getId(),
                                ReviewStatus.ACTIVE
                        )
                        .orElse(0.0))
                .map(average -> Math.round(average * 10) / 10.0)
                .orElse(0.0);

        int reviewCount = movieOptional
                .map(Movie::getReviewCount)
                .orElse(0);

        List<MovieWatchlistResponse> watchlists = userId == null
                ? List.of()
                : watchlistRepository.findAllContainingMovie(userId, tmdbMovieId).stream()
                        .map(MovieWatchlistResponse::from)
                        .toList();

        return MovieDetailResponse.from(
                detail,
                cineonRating,
                reviewCount,
                watchlists
        );
    }

    /**
     * 리뷰 작성이나 보고 싶어요 추가처럼 영화 참조가 필요할 때 호출한다.
     * 단순 조회한 영화는 DB에 저장하지 않는다.
     */
    @Transactional
    public Movie findOrCreate(Long tmdbMovieId) {
        validateTmdbMovieId(tmdbMovieId);
        return movieRepository.findByTmdbMovieId(tmdbMovieId)
                .orElseGet(() -> saveFromTmdb(tmdbClient.getMovieDetail(tmdbMovieId)));
    }

    private Movie saveFromTmdb(TmdbMovieDetail detail) {
        String genres = detail.genres() == null
                ? ""
                : String.join(",", detail.genres().stream().map(TmdbGenre::name).toList());

        Movie movie = Movie.builder()
                .tmdbMovieId(detail.id())
                .title(detail.title())
                .originalTitle(detail.originalTitle())
                .overview(detail.overview())
                .posterPath(detail.posterPath())
                .backdropPath(detail.backdropPath())
                .releaseDate(detail.releaseDate())
                .runtime(detail.runtime())
                .tmdbRating(detail.voteAverage())
                .genres(genres)
                .build();

        return movieRepository.save(movie);
    }

    private List<MovieCardResponse> toCardResponses(
            List<TmdbMovieSummary> movies,
            int limit
    ) {
        return safeResults(movies).stream()
                .limit(limit)
                .map(MovieCardResponse::from)
                .toList();
    }

    private List<TmdbMovieSummary> safeResults(List<TmdbMovieSummary> results) {
        return results == null ? List.of() : results;
    }

    private void validatePagination(int page, int limit) {
        if (page < 1 || limit < 1 || limit > MAX_LIMIT) {
            throw new MovieBadRequestException();
        }
    }

    private void validatePreviewLimit(int limit) {
        if (limit < 1 || limit > TMDB_PAGE_SIZE) {
            throw new MovieBadRequestException();
        }
    }

    private void validateTmdbMovieId(Long tmdbMovieId) {
        if (tmdbMovieId == null || tmdbMovieId < 1) {
            throw new MovieBadRequestException();
        }
    }
}

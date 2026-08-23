package com.cineon.movie;

import com.cineon.movie.exception.MovieBadRequestException;
import com.cineon.movie.tmdb.TmdbClient;
import com.cineon.movie.tmdb.dto.*;
import com.cineon.review.ReviewRepository;
import com.cineon.watchlist.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static com.cineon.support.TestFixtures.movie;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovieServiceTest {
    @Mock TmdbClient tmdbClient;
    @Mock MovieRepository movieRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock WatchlistRepository watchlistRepository;
    MovieService service;

    @BeforeEach void setUp() {
        service = new MovieService(tmdbClient, movieRepository, reviewRepository, watchlistRepository);
    }

    @Test @DisplayName("애플리케이션 페이지가 TMDB 페이지 경계를 넘으면 두 페이지 결과를 합친다")
    void paginatedMoviesAcrossTmdbPages() {
        when(tmdbClient.getPopularMovies(1)).thenReturn(page(1, 2, 30, summaries(1, 20)));
        when(tmdbClient.getPopularMovies(2)).thenReturn(page(2, 2, 30, summaries(21, 30)));

        var response = service.getMovies(2, 15);

        assertThat(response.movies()).extracting("tmdbMovieId")
                .containsExactlyElementsOf(LongStream.rangeClosed(16, 30).mapToObj(String::valueOf).toList());
        assertThat(response.hasNext()).isFalse();
    }

    @Test @DisplayName("검색어를 정규화해 TMDB 검색에 전달한다")
    void searchMovies() {
        when(tmdbClient.searchMovies("matrix", 1)).thenReturn(page(1, 1, 1, summaries(1, 1)));
        assertThat(service.searchMovies(" matrix ", 1, 10).movies()).hasSize(1);
    }

    @Test @DisplayName("페이지, limit, 검색어, 영화 ID의 잘못된 입력을 거절한다")
    void validation() {
        assertThatThrownBy(() -> service.getMovies(0, 10)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.getMovies(1, 0)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.getMovies(1, 41)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.getFeaturedMovies(0)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.getPopularMovies(21)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.searchMovies(null, 1, 10)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.searchMovies(" ", 1, 10)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.findOrCreate(null)).isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> service.findOrCreate(0L)).isInstanceOf(MovieBadRequestException.class);
    }

    @Test @DisplayName("DB에 영화가 있으면 외부 API를 호출하지 않는다")
    void findExistingMovie() {
        Movie movie = movie(1, 100);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        assertThat(service.findOrCreate(100L)).isSameAs(movie);
        verifyNoInteractions(tmdbClient);
    }

    @Test @DisplayName("DB에 영화가 없으면 TMDB 상세 정보로 저장한다")
    void createMovieFromTmdb() {
        TmdbMovieDetail detail = detail(100L);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.empty());
        when(tmdbClient.getMovieDetail(100L)).thenReturn(detail);
        when(movieRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Movie result = service.findOrCreate(100L);

        assertThat(result.getTmdbMovieId()).isEqualTo(100L);
        assertThat(result.getGenres()).isEqualTo("Drama,Action");
    }

    @Test @DisplayName("장르 정보가 없으면 빈 장르 문자열로 영화를 저장한다")
    void createMovieWithoutGenres() {
        TmdbMovieDetail detail = new TmdbMovieDetail(
                100L, "title", "original", "overview", "/p", "/b",
                LocalDate.of(2020, 1, 1), 8.0, 120, null);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.empty());
        when(tmdbClient.getMovieDetail(100L)).thenReturn(detail);
        when(movieRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        assertThat(service.findOrCreate(100L).getGenres()).isEmpty();
    }

    @Test @DisplayName("영화 상세의 시네온 평점을 소수 첫째 자리로 반올림한다")
    void movieDetail() {
        Movie movie = movie(1, 100);
        when(tmdbClient.getMovieDetail(100L)).thenReturn(detail(100L));
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.findAverageRatingByMovieIdAndStatus(anyLong(), any())).thenReturn(Optional.of(3.56));

        var response = service.getMovieDetail(100L, null);
        assertThat(response.cineonRating()).isEqualTo(3.6);
        assertThat(response.watchlists()).isEmpty();
        verifyNoInteractions(watchlistRepository);
    }

    @Test @DisplayName("TMDB가 null 영화 목록을 반환하면 빈 목록으로 처리한다")
    void nullResults() {
        when(tmdbClient.getNowPlayingMovies(1)).thenReturn(page(1, 1, 0, null));
        assertThat(service.getFeaturedMovies(10).movies()).isEmpty();
    }

    @Test @DisplayName("사용자의 워치리스트에 영화가 있으면 상세 응답을 표시한다")
    void movieDetailWithWatchlist() {
        Movie movie = movie(1, 100);
        var watchlist = com.cineon.support.TestFixtures.watchlist(5, com.cineon.support.TestFixtures.user(1), "Favorites");
        when(tmdbClient.getMovieDetail(100L)).thenReturn(detail(100L));
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(watchlistRepository.findAllContainingMovie(1L, 100L)).thenReturn(List.of(watchlist));
        var response = service.getMovieDetail(100L, 1L);
        assertThat(response.watchlisted()).isTrue();
        assertThat(response.watchlists()).extracting("watchlistId").containsExactly("5");
    }

    @Test @DisplayName("마지막 결과 직전 페이지는 다음 페이지를 표시한다")
    void hasNextBoundary() {
        when(tmdbClient.getPopularMovies(1)).thenReturn(page(1, 2, 21, summaries(1, 20)));
        var response = service.getMovies(1, 20);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextPage()).isEqualTo(2);
    }

    @Test @DisplayName("마지막 TMDB 페이지의 결과가 limit보다 적어도 추가 페이지를 요청하지 않는다")
    void partialLastPage() {
        when(tmdbClient.getPopularMovies(1)).thenReturn(page(1, 1, 3, summaries(1, 3)));
        var response = service.getMovies(1, 10);
        assertThat(response.movies()).hasSize(3);
        assertThat(response.hasNext()).isFalse();
        verify(tmdbClient, times(1)).getPopularMovies(1);
    }

    @Test @DisplayName("TMDB 한 페이지의 일부만 필요한 경우 limit에서 수집을 중단한다")
    void stopsCollectingAtLimit() {
        when(tmdbClient.getPopularMovies(1)).thenReturn(page(1, 1, 20, summaries(1, 20)));
        assertThat(service.getMovies(1, 5).movies()).hasSize(5);
    }

    private static TmdbMoviePage page(int page, int totalPages, int total, List<TmdbMovieSummary> results) {
        return new TmdbMoviePage(page, totalPages, total, results);
    }

    private static List<TmdbMovieSummary> summaries(long from, long to) {
        return LongStream.rangeClosed(from, to).mapToObj(id ->
                new TmdbMovieSummary(id, "movie" + id, null, null, "/p", null, LocalDate.of(2020, 1, 1), 8.0)
        ).toList();
    }

    private static TmdbMovieDetail detail(long id) {
        return new TmdbMovieDetail(id, "title", "original", "overview", "/p", "/b",
                LocalDate.of(2020, 1, 1), 8.0, 120,
                List.of(new TmdbGenre(1L, "Drama"), new TmdbGenre(2L, "Action")));
    }
}

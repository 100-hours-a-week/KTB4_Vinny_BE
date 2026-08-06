package com.cineon.movie;

import com.cineon.movie.dto.response.MovieListResponse;
import com.cineon.movie.exception.MovieBadRequestException;
import com.cineon.movie.tmdb.TmdbClient;
import com.cineon.movie.tmdb.dto.TmdbGenre;
import com.cineon.movie.tmdb.dto.TmdbMovieDetail;
import com.cineon.movie.tmdb.dto.TmdbMoviePage;
import com.cineon.movie.tmdb.dto.TmdbMovieSummary;
import com.cineon.review.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovieServiceTest {
    @Mock
    private TmdbClient tmdbClient;

    @Mock
    private MovieRepository movieRepository;

    @Mock
    private ReviewRepository reviewRepository;

    private MovieService movieService;

    @BeforeEach
    void setUp() {
        movieService = new MovieService(tmdbClient, movieRepository, reviewRepository);
    }

    @Test
    void limit30목록은_TMDB두페이지를_합쳐서_반환한다() {
        when(tmdbClient.getPopularMovies(1)).thenReturn(page(1, 40, 2, 1));
        when(tmdbClient.getPopularMovies(2)).thenReturn(page(2, 40, 2, 21));

        MovieListResponse response = movieService.getMovies(1, 30);

        assertThat(response.movies()).hasSize(30);
        assertThat(response.movies().getFirst().tmdbMovieId()).isEqualTo(1L);
        assertThat(response.movies().getLast().tmdbMovieId()).isEqualTo(30L);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextPage()).isEqualTo(2);
    }

    @Test
    void 논리페이지의_중간오프셋부터_목록을_반환한다() {
        when(tmdbClient.getPopularMovies(2)).thenReturn(page(2, 60, 3, 21));
        when(tmdbClient.getPopularMovies(3)).thenReturn(page(3, 60, 3, 41));

        MovieListResponse response = movieService.getMovies(2, 30);

        assertThat(response.movies()).hasSize(30);
        assertThat(response.movies().getFirst().tmdbMovieId()).isEqualTo(31L);
        assertThat(response.movies().getLast().tmdbMovieId()).isEqualTo(60L);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextPage()).isNull();
    }

    @Test
    void 리뷰용_영화가_DB에_있으면_TMDB를_호출하지_않는다() {
        Movie movie = Movie.builder().tmdbMovieId(10L).title("existing").build();
        when(movieRepository.findByTmdbMovieId(10L)).thenReturn(Optional.of(movie));

        Movie result = movieService.findOrCreateForReview(10L);

        assertThat(result).isSameAs(movie);
        verifyNoInteractions(tmdbClient);
        verify(movieRepository, never()).save(any());
    }

    @Test
    void 리뷰용_영화가_DB에_없으면_TMDB상세를_저장한다() {
        TmdbMovieDetail detail = new TmdbMovieDetail(
                10L,
                "영화",
                "Movie",
                "줄거리",
                "/poster.jpg",
                "/backdrop.jpg",
                LocalDate.of(2020, 1, 2),
                8.6,
                120,
                List.of(new TmdbGenre(1L, "드라마"))
        );
        when(movieRepository.findByTmdbMovieId(10L)).thenReturn(Optional.empty());
        when(tmdbClient.getMovieDetail(10L)).thenReturn(detail);
        when(movieRepository.save(any(Movie.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Movie saved = movieService.findOrCreateForReview(10L);

        assertThat(saved.getTmdbMovieId()).isEqualTo(10L);
        assertThat(saved.getTitle()).isEqualTo("영화");
        assertThat(saved.getGenres()).isEqualTo("드라마");
        verify(movieRepository).save(any(Movie.class));
    }

    @Test
    void 잘못된_페이지요청은_거절한다() {
        assertThatThrownBy(() -> movieService.getMovies(0, 30))
                .isInstanceOf(MovieBadRequestException.class);
        assertThatThrownBy(() -> movieService.getMovies(1, 41))
                .isInstanceOf(MovieBadRequestException.class);
    }

    @Test
    void 검색어의_앞뒤공백을_제거하고_검색결과를_반환한다() {
        when(tmdbClient.searchMovies("기생충", 1)).thenReturn(page(1, 1, 1, 1));

        MovieListResponse response = movieService.searchMovies("  기생충  ", 1, 20);

        assertThat(response.movies()).hasSize(20);
        assertThat(response.hasNext()).isFalse();
        verify(tmdbClient).searchMovies("기생충", 1);
    }

    @Test
    void 빈_검색어는_거절한다() {
        assertThatThrownBy(() -> movieService.searchMovies("   ", 1, 20))
                .isInstanceOf(MovieBadRequestException.class);
        verifyNoInteractions(tmdbClient);
    }

    private TmdbMoviePage page(int page, int totalResults, int totalPages, int firstId) {
        List<TmdbMovieSummary> results = IntStream.range(firstId, firstId + 20)
                .mapToObj(this::summary)
                .toList();
        return new TmdbMoviePage(page, totalPages, totalResults, results);
    }

    private TmdbMovieSummary summary(int id) {
        return new TmdbMovieSummary(
                (long) id,
                "영화 " + id,
                "Movie " + id,
                "줄거리",
                "/poster.jpg",
                "/backdrop.jpg",
                LocalDate.of(2020, 1, 1),
                8.6
        );
    }
}

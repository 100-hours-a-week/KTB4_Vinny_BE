package com.cineon.movie.dto.response;

import com.cineon.movie.tmdb.dto.TmdbMovieDetail;
import com.cineon.movie.tmdb.dto.TmdbMovieSummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MovieResponseTest {
    @Test
    @DisplayName("대표 영화는 개봉일 유무에 따라 개봉 연도를 변환한다")
    void featuredMovieReleaseYear() {
        var released = new TmdbMovieSummary(
                1L, "title", "original", "overview", "/poster", "/backdrop",
                LocalDate.of(2025, 3, 1), 8.0);
        var unknown = new TmdbMovieSummary(
                2L, "title", "original", "overview", "/poster", "/backdrop",
                null, 8.0);
        assertThat(FeaturedMovieResponse.from(released).releaseYear()).isEqualTo(2025);
        assertThat(FeaturedMovieResponse.from(unknown).releaseYear()).isNull();
    }

    @Test
    @DisplayName("장르 정보가 없는 영화 상세는 빈 장르 목록을 반환한다")
    void detailWithoutGenres() {
        var detail = new TmdbMovieDetail(
                1L, "title", "original", "overview", "/poster", "/backdrop",
                LocalDate.of(2025, 3, 1), 8.0, 120, null);
        var response = MovieDetailResponse.from(detail, 0.0, 0, List.of());
        assertThat(response.genres()).isEmpty();
        assertThat(response.watchlisted()).isFalse();
    }
}

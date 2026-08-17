package com.cineon.movie.tmdb;

import com.cineon.exception.ErrorCode;
import com.cineon.movie.exception.MovieNotFoundException;
import com.cineon.movie.exception.TmdbApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class TmdbClientTest {
    private MockRestServiceServer server;
    private TmdbClient client;

    @BeforeEach void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://tmdb.test");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TmdbClient(builder.build(),
                new TmdbProperties("https://tmdb.test", "access-token", "ko-KR", "KR"));
    }

    @Test @DisplayName("인기 영화 요청에 인증과 조회 조건을 포함하고 응답을 반환한다")
    void popularMovies() {
        server.expect(requestTo("https://tmdb.test/movie/popular?language=ko-KR&region=KR&page=2"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andRespond(withSuccess("{\"page\":2,\"total_pages\":3,\"total_results\":50,\"results\":[]}",
                        MediaType.APPLICATION_JSON));
        assertThat(client.getPopularMovies(2).page()).isEqualTo(2);
        server.verify();
    }

    @Test @DisplayName("TMDB 상세 조회의 404를 영화 없음 예외로 변환한다")
    void detailNotFound() {
        server.expect(requestTo("https://tmdb.test/movie/100?language=ko-KR"))
                .andRespond(withResourceNotFound());
        assertThatThrownBy(() -> client.getMovieDetail(100L)).isInstanceOf(MovieNotFoundException.class);
    }

    @Test @DisplayName("TMDB 인증 실패와 빈 설정을 도메인 오류로 변환한다")
    void errors() {
        server.expect(requestTo("https://tmdb.test/search/movie?query=matrix&language=ko-KR&region=KR&page=1"))
                .andRespond(withUnauthorizedRequest());
        assertThatThrownBy(() -> client.searchMovies("matrix", 1))
                .isInstanceOfSatisfying(TmdbApiException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TMDB_UNAUTHORIZED));

        TmdbClient unconfigured = new TmdbClient(RestClient.create(),
                new TmdbProperties("", " ", "ko-KR", "KR"));
        assertThatThrownBy(() -> unconfigured.getPopularMovies(1))
                .isInstanceOfSatisfying(TmdbApiException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TMDB_CONFIGURATION_ERROR));
    }
}

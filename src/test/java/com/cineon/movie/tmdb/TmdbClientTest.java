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

import java.io.IOException;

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

    @Test @DisplayName("영화 검색 성공 응답을 반환한다")
    void searchMovies() {
        server.expect(requestTo("https://tmdb.test/search/movie?query=matrix&language=ko-KR&region=KR&page=1"))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andRespond(withSuccess(
                        "{\"page\":1,\"total_pages\":1,\"total_results\":0,\"results\":[]}",
                        MediaType.APPLICATION_JSON));
        assertThat(client.searchMovies("matrix", 1).results()).isEmpty();
    }

    @Test @DisplayName("영화 상세 성공 응답을 반환한다")
    void movieDetail() {
        server.expect(requestTo("https://tmdb.test/movie/100?language=ko-KR"))
                .andRespond(withSuccess(
                        "{\"id\":100,\"title\":\"Movie\",\"runtime\":120,\"vote_average\":8.0,\"genres\":[]}",
                        MediaType.APPLICATION_JSON));
        assertThat(client.getMovieDetail(100L).id()).isEqualTo(100L);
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

    @Test @DisplayName("빈 TMDB 응답 본문을 API 오류로 변환한다")
    void emptyResponse() {
        server.expect(requestTo("https://tmdb.test/movie/popular?language=ko-KR&region=KR&page=1"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));
        assertApiError(() -> client.getPopularMovies(1), ErrorCode.TMDB_API_ERROR);
    }

    @Test @DisplayName("검색과 상세의 빈 응답 본문도 API 오류로 변환한다")
    void emptySearchAndDetailResponse() {
        server.expect(requestTo("https://tmdb.test/search/movie?query=matrix&language=ko-KR&region=KR&page=1"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://tmdb.test/movie/100?language=ko-KR"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertApiError(() -> client.searchMovies("matrix", 1), ErrorCode.TMDB_API_ERROR);
        assertApiError(() -> client.getMovieDetail(100L), ErrorCode.TMDB_API_ERROR);
    }

    @Test @DisplayName("404 이외 TMDB HTTP 오류를 일반 API 오류로 변환한다")
    void serverError() {
        server.expect(requestTo("https://tmdb.test/movie/100?language=ko-KR"))
                .andRespond(withServerError());
        assertApiError(() -> client.getMovieDetail(100L), ErrorCode.TMDB_API_ERROR);
    }

    @Test @DisplayName("TMDB 네트워크 오류를 일반 API 오류로 변환한다")
    void networkError() {
        server.expect(requestTo("https://tmdb.test/movie/now_playing?language=ko-KR&region=KR&page=1"))
                .andRespond(withException(new IOException("network")));
        assertApiError(() -> client.getNowPlayingMovies(1), ErrorCode.TMDB_API_ERROR);
    }

    private void assertApiError(org.assertj.core.api.ThrowableAssert.ThrowingCallable action, ErrorCode code) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(TmdbApiException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(code));
    }
}

package com.cineon.movie.tmdb;

import com.cineon.exception.ErrorCode;
import com.cineon.movie.exception.MovieNotFoundException;
import com.cineon.movie.exception.TmdbApiException;
import com.cineon.movie.tmdb.dto.TmdbMovieDetail;
import com.cineon.movie.tmdb.dto.TmdbMoviePage;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
public class TmdbClient {
    private final RestClient tmdbRestClient;
    private final TmdbProperties properties;

    public TmdbMoviePage getPopularMovies(int page) {
        return getMoviePage("/movie/popular", page);
    }

    public TmdbMoviePage getNowPlayingMovies(int page) {
        return getMoviePage("/movie/now_playing", page);
    }

    public TmdbMoviePage searchMovies(String query, int page) {
        validateConfiguration();

        try {
            TmdbMoviePage response = tmdbRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search/movie")
                            .queryParam("query", query)
                            .queryParam("language", properties.language())
                            .queryParam("region", properties.region())
                            .queryParam("page", page)
                            .build())
                    .headers(headers -> headers.setBearerAuth(properties.accessToken()))
                    .retrieve()
                    .body(TmdbMoviePage.class);

            if (response == null) {
                throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
            }
            return response;
        } catch (RestClientResponseException exception) {
            throw mapException(exception.getStatusCode());
        } catch (RestClientException exception) {
            throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
        }
    }

    public TmdbMovieDetail getMovieDetail(Long tmdbMovieId) {
        validateConfiguration();

        try {
            TmdbMovieDetail response = tmdbRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/movie/{movieId}")
                            .queryParam("language", properties.language())
                            .build(tmdbMovieId))
                    .headers(headers -> headers.setBearerAuth(properties.accessToken()))
                    .retrieve()
                    .body(TmdbMovieDetail.class);

            if (response == null) {
                throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
            }
            return response;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new MovieNotFoundException();
            }
            throw mapException(exception.getStatusCode());
        } catch (RestClientException exception) {
            throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
        }
    }

    private TmdbMoviePage getMoviePage(String path, int page) {
        validateConfiguration();

        try {
            TmdbMoviePage response = tmdbRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(path)
                            .queryParam("language", properties.language())
                            .queryParam("region", properties.region())
                            .queryParam("page", page)
                            .build())
                    .headers(headers -> headers.setBearerAuth(properties.accessToken()))
                    .retrieve()
                    .body(TmdbMoviePage.class);

            if (response == null) {
                throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
            }
            return response;
        } catch (RestClientResponseException exception) {
            throw mapException(exception.getStatusCode());
        } catch (RestClientException exception) {
            throw new TmdbApiException(ErrorCode.TMDB_API_ERROR);
        }
    }

    private void validateConfiguration() {
        if (!StringUtils.hasText(properties.accessToken())) {
            throw new TmdbApiException(ErrorCode.TMDB_CONFIGURATION_ERROR);
        }
    }

    private TmdbApiException mapException(HttpStatusCode statusCode) {
        if (statusCode.value() == 401) {
            return new TmdbApiException(ErrorCode.TMDB_UNAUTHORIZED);
        }
        return new TmdbApiException(ErrorCode.TMDB_API_ERROR);
    }
}

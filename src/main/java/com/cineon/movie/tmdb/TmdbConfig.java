package com.cineon.movie.tmdb;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(TmdbProperties.class)
public class TmdbConfig {

    @Bean
    RestClient tmdbRestClient(RestClient.Builder builder, TmdbProperties properties) {
        return builder
                .baseUrl(properties.baseUrl())
                .build();
    }
}

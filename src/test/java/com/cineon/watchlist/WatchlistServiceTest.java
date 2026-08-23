package com.cineon.watchlist;

import com.cineon.movie.Movie;
import com.cineon.movie.MovieService;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.exception.UserNotFoundException;
import com.cineon.watchlist.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static com.cineon.support.TestFixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WatchlistServiceTest {
    @Mock UserRepository userRepository;
    @Mock WatchlistRepository watchlistRepository;
    @Mock WatchlistItemRepository itemRepository;
    @Mock MovieService movieService;
    WatchlistService service;
    User user;
    Watchlist watchlist;

    @BeforeEach void setUp() {
        service = new WatchlistService(userRepository, watchlistRepository, itemRepository, movieService);
        user = user(1);
        watchlist = watchlist(10, user, "Favorites");
    }

    @Test @DisplayName("워치리스트 이름의 앞뒤 공백을 제거해 생성한다")
    void createWatchlist() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(watchlistRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var response = service.createWatchlist(1L, " Favorites ");
        assertThat(response.name()).isEqualTo("Favorites");
    }

    @Test @DisplayName("사용자의 워치리스트 목록을 조회하고 빈 목록도 반환한다")
    void getWatchlists() {
        when(watchlistRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(1L))
                .thenReturn(List.of(watchlist));
        assertThat(service.getWatchlists(1L).watchlists())
                .extracting("watchlistId", "name")
                .containsExactly(tuple("10", "Favorites"));

        when(watchlistRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(2L))
                .thenReturn(List.of());
        assertThat(service.getWatchlists(2L).watchlists()).isEmpty();
    }

    @Test @DisplayName("사용자가 없거나 이름이 잘못됐거나 중복이면 생성을 거절한다")
    void createFailures() {
        assertThatThrownBy(() -> service.createWatchlist(1L, " ")).isInstanceOf(WatchlistBadRequestException.class);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createWatchlist(1L, "name")).isInstanceOf(UserNotFoundException.class);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(watchlistRepository.existsByUserIdAndNameIgnoreCase(1L, "name")).thenReturn(true);
        assertThatThrownBy(() -> service.createWatchlist(1L, "name"))
                .isInstanceOf(DuplicateWatchlistNameException.class);
    }

    @Test @DisplayName("소유한 워치리스트의 이름을 변경한다")
    void rename() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        var response = service.renameWatchlist(1L, 10L, " Renamed ");
        assertThat(response.name()).isEqualTo("Renamed");
        verify(watchlistRepository).flush();
    }

    @Test @DisplayName("이름 변경 중 DB 중복 충돌은 도메인 예외로 변환한다")
    void renameConstraintViolation() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        doThrow(dataViolation("UQ_WATCHLISTS_USER_NAME")).when(watchlistRepository).flush();
        assertThatThrownBy(() -> service.renameWatchlist(1L, 10L, "Renamed"))
                .isInstanceOf(DuplicateWatchlistNameException.class);
    }

    @Test @DisplayName("이름 변경 중 알 수 없는 DB 오류는 그대로 전파한다")
    void renameUnknownConstraintViolation() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        DataIntegrityViolationException exception = new DataIntegrityViolationException("db error");
        doThrow(exception).when(watchlistRepository).flush();
        assertThatThrownBy(() -> service.renameWatchlist(1L, 10L, "Renamed")).isSameAs(exception);
    }

    @Test @DisplayName("소유한 워치리스트의 항목을 먼저 정리한 뒤 삭제한다")
    void deleteWatchlist() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        service.deleteWatchlist(1L, 10L);
        InOrder order = inOrder(itemRepository, watchlistRepository);
        order.verify(itemRepository).deleteAllByWatchlistId(10L);
        order.verify(watchlistRepository).delete(watchlist);
    }

    @Test @DisplayName("워치리스트 영화 목록의 페이지 메타데이터를 반환한다")
    void getMovies() {
        Movie movie = movie(1, 100);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(itemRepository.findAllByWatchlistIdOrderByCreatedAtDescIdDesc(eq(10L), any()))
                .thenReturn(new PageImpl<>(List.of(new WatchlistItem(watchlist, movie))));
        var response = service.getMovies(1L, 10L, 1, 20);
        assertThat(response.movies()).hasSize(1);
        assertThat(response.totalCount()).isEqualTo(1);
        assertThat(response.hasNext()).isFalse();
    }

    @Test @DisplayName("다음 영화 페이지가 있으면 다음 페이지 번호를 반환한다")
    void getMoviesWithNextPage() {
        Movie movie = movie(1, 100);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(itemRepository.findAllByWatchlistIdOrderByCreatedAtDescIdDesc(eq(10L), any()))
                .thenReturn(new PageImpl<>(
                        List.of(new WatchlistItem(watchlist, movie)),
                        PageRequest.of(0, 1),
                        2
                ));
        var response = service.getMovies(1L, 10L, 1, 1);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextPage()).isEqualTo(2);
        assertThat(response.totalCount()).isEqualTo(2);
    }

    @Test @DisplayName("영화를 추가하고 중복 추가는 거절한다")
    void addMovie() {
        Movie movie = movie(1, 100);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        when(itemRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        assertThat(service.addMovie(1L, 10L, 100L).tmdbMovieId()).isEqualTo("100");

        when(itemRepository.existsByWatchlistIdAndMovieId(10L, 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.addMovie(1L, 10L, 100L))
                .isInstanceOf(DuplicateWatchlistItemException.class);
    }

    @Test @DisplayName("영화 삭제 결과가 0이면 항목 없음 예외가 발생한다")
    void removeMissingMovie() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(itemRepository.deleteByWatchlistIdAndMovieTmdbMovieId(10L, 100L)).thenReturn(0L);
        assertThatThrownBy(() -> service.removeMovie(1L, 10L, 100L))
                .isInstanceOf(WatchlistItemNotFoundException.class);
    }

    @Test @DisplayName("워치리스트 영화를 정상적으로 제거한다")
    void removeMovie() {
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(itemRepository.deleteByWatchlistIdAndMovieTmdbMovieId(10L, 100L)).thenReturn(1L);
        assertThatCode(() -> service.removeMovie(1L, 10L, 100L)).doesNotThrowAnyException();
    }

    @Test @DisplayName("잘못된 워치리스트 ID, 소유권, 페이지 입력을 거절한다")
    void validation() {
        assertThatThrownBy(() -> service.deleteWatchlist(1L, 0L)).isInstanceOf(WatchlistBadRequestException.class);
        assertThatThrownBy(() -> service.deleteWatchlist(1L, null)).isInstanceOf(WatchlistBadRequestException.class);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deleteWatchlist(1L, 10L)).isInstanceOf(WatchlistNotFoundException.class);
        assertThatThrownBy(() -> service.getMovies(1L, 10L, 0, 20)).isInstanceOf(WatchlistBadRequestException.class);
        assertThatThrownBy(() -> service.getMovies(1L, 10L, 1, 0)).isInstanceOf(WatchlistBadRequestException.class);
        assertThatThrownBy(() -> service.getMovies(1L, 10L, 1, 41)).isInstanceOf(WatchlistBadRequestException.class);
        assertThatThrownBy(() -> service.createWatchlist(1L, null)).isInstanceOf(WatchlistBadRequestException.class);
        assertThatThrownBy(() -> service.createWatchlist(1L, "a".repeat(51))).isInstanceOf(WatchlistBadRequestException.class);
    }

    @Test @DisplayName("DB의 워치리스트 이름 제약조건 충돌을 중복 이름 예외로 변환한다")
    void createConstraintViolation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(watchlistRepository.saveAndFlush(any())).thenThrow(dataViolation("UQ_WATCHLISTS_USER_NAME"));
        assertThatThrownBy(() -> service.createWatchlist(1L, "Favorites"))
                .isInstanceOf(DuplicateWatchlistNameException.class);
    }

    @Test @DisplayName("DB의 워치리스트 영화 제약조건 충돌을 중복 항목 예외로 변환한다")
    void itemConstraintViolation() {
        Movie movie = movie(1, 100);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        when(itemRepository.saveAndFlush(any())).thenThrow(dataViolation("UQ_WATCHLIST_ITEMS_WATCHLIST_MOVIE"));
        assertThatThrownBy(() -> service.addMovie(1L, 10L, 100L))
                .isInstanceOf(DuplicateWatchlistItemException.class);
    }

    @Test @DisplayName("영화 추가 중 알 수 없는 DB 오류는 그대로 전파한다")
    void itemUnknownConstraintViolation() {
        Movie movie = movie(1, 100);
        when(watchlistRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(watchlist));
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        DataIntegrityViolationException exception = dataViolation(null);
        when(itemRepository.saveAndFlush(any())).thenThrow(exception);
        assertThatThrownBy(() -> service.addMovie(1L, 10L, 100L)).isSameAs(exception);
    }

    @Test @DisplayName("알 수 없는 DB 제약조건 오류는 그대로 전파한다")
    void unknownConstraintViolation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        DataIntegrityViolationException exception = dataViolation("OTHER_CONSTRAINT");
        when(watchlistRepository.saveAndFlush(any())).thenThrow(exception);
        assertThatThrownBy(() -> service.createWatchlist(1L, "Favorites")).isSameAs(exception);
    }

    private static DataIntegrityViolationException dataViolation(String constraintName) {
        return new DataIntegrityViolationException("constraint",
                new ConstraintViolationException("constraint", new SQLException(), constraintName));
    }
}

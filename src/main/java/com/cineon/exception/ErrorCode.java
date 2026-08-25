package com.cineon.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@AllArgsConstructor
@Getter
public enum ErrorCode {
    //공통
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "입력값이 유효하지 않습니다."),
    MISSING_REQUEST_PARAMETER(HttpStatus.BAD_REQUEST, "입력값이 비었습니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "요청 구조가 잘못되었습니다."),

    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "인증이 만료되었습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "인증 정보가 유효하지 않습니다."),
    TOKEN_NOT_FOUND(HttpStatus.UNAUTHORIZED, "인증 정보가 없습니다."),

    // 영화/TMDB 실패
    MOVIE_BAD_REQUEST(HttpStatus.BAD_REQUEST, "MOVIE_BAD_REQUEST"),
    MOVIE_NOT_FOUND(HttpStatus.NOT_FOUND, "MOVIE_NOT_FOUND"),
    TMDB_UNAUTHORIZED(HttpStatus.BAD_GATEWAY, "TMDB_UNAUTHORIZED"),
    TMDB_API_ERROR(HttpStatus.BAD_GATEWAY, "TMDB_API_ERROR"),
    TMDB_CONFIGURATION_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "TMDB_CONFIGURATION_ERROR"),

    //유저 실패
    LOGIN_INPUT_INVALID(HttpStatus.BAD_REQUEST, "아이디 또는 비밀번호를 확인해주세요"),
    AUTH_PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "중복된 이메일입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "중복된 닉네임입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    PROFILE_IMAGE_EXCEPTION(HttpStatus.BAD_REQUEST, "프로필 이미지 업로드에 실패했습니다."),

    // 리뷰 실패
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "리뷰를 찾을 수 없습니다."),
    DUPLICATE_REVIEW(HttpStatus.CONFLICT, "이미 작성한 리뷰가 있습니다."),
    NOT_REVIEW_OWNER(HttpStatus.FORBIDDEN, "본인이 작성한 리뷰만 수정/삭제할 수 있습니다."),
    REVIEW_BAD_REQUEST(HttpStatus.BAD_REQUEST, "리뷰 요청값이 올바르지 않습니다."),

    // 리뷰 좋아요 실패
    REVIEW_LIKE_BAD_REQUEST(HttpStatus.BAD_REQUEST, "리뷰 좋아요 요청값이 올바르지 않습니다.");
    REVIEW_LIKE_BAD_REQUEST(HttpStatus.BAD_REQUEST, "리뷰 좋아요 요청값이 올바르지 않습니다."),
    REVIEW_LIKE_CONFLICT(HttpStatus.CONFLICT, "리뷰 좋아요 처리 중 충돌이 발생했습니다."),

    // 보고 싶어요 실패
    WATCHLIST_NOT_FOUND(HttpStatus.NOT_FOUND, "폴더를 찾을 수 없습니다."),
    WATCHLIST_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "폴더에서 해당 영화를 찾을 수 없습니다."),
    DUPLICATE_WATCHLIST_NAME(HttpStatus.CONFLICT, "같은 이름의 폴더가 이미 있습니다."),
    DUPLICATE_WATCHLIST_ITEM(HttpStatus.CONFLICT, "이미 해당 폴더에 추가된 영화입니다."),
    WATCHLIST_BAD_REQUEST(HttpStatus.BAD_REQUEST, "보고 싶어요 요청값이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String message;
}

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

    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "토큰이 유효하지 않습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "서명이 맞지 않는 토큰입니다."),
    TOKEN_NOT_FOUND(HttpStatus.UNAUTHORIZED, "토큰이 없습니다."),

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

    //게시글 실패
    INVALID_PAGE_NUMBER(HttpStatus.BAD_REQUEST, "페이지 번호는 0보다 커야 합니다."),
    PAGE_SIZE_EXCEEDED(HttpStatus.BAD_REQUEST, "size가 너무 큽니다."),
    INVALID_PAGE_SIZE(HttpStatus.BAD_REQUEST, "size는 0보다 커야 합니다."),
    PAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "경로가 잘못되었습니다."),
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "게시글이 존재하지 않습니다."),
    URL_NOT_FOUND(HttpStatus.NOT_FOUND, "경로가 올바르지 않습니다."),
    NOT_POST_OWNER_EXCEPTION(HttpStatus.FORBIDDEN, "본인이 작성한 게시글만 수정/삭제할 수 있습니다."),

    //댓글 실패
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글이 존재하지 않습니다."),
    NOT_COMMENT_OWNER_EXCEPTION(HttpStatus.FORBIDDEN, "본인이 작성한 댓글만 수정/삭제할 수 있습니다.");

    private final HttpStatus status;
    private final String message;
}

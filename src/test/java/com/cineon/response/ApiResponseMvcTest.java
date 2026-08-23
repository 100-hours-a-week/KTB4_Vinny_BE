package com.cineon.response;

import com.cineon.exception.GlobalExceptionHandler;
import com.cineon.review.exception.NotReviewOwnerException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiResponseMvcTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void 생성_성공시_201과_응답본문을_반환한다() throws Exception {
        mockMvc.perform(post("/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"cineon\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.message").doesNotExist());
    }

    @Test
    void 데이터가_있는_성공응답을_반환한다() throws Exception {
        mockMvc.perform(get("/test").param("query", "movie"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.query").value("movie"))
                .andExpect(jsonPath("$.message").doesNotExist());
    }

    @Test
    void validation_실패시_공통_오류를_반환한다() throws Exception {
        mockMvc.perform(post("/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.message").value("입력값이 유효하지 않습니다."))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void 잘못된_JSON은_INVALID_REQUEST_BODY로_응답한다() throws Exception {
        mockMvc.perform(post("/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("요청 구조가 잘못되었습니다."));
    }

    @Test
    void 필수_파라미터가_없으면_MISSING_REQUEST_PARAMETER로_응답한다() throws Exception {
        mockMvc.perform(get("/test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("입력값이 비었습니다."));
    }

    @Test
    void 권한이_없는_리뷰_작업은_403으로_응답한다() throws Exception {
        mockMvc.perform(get("/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.message")
                        .value("본인이 작성한 리뷰만 수정/삭제할 수 있습니다."));
    }

    @RestController
    static class TestController {

        @PostMapping("/test")
        @ResponseStatus(HttpStatus.CREATED)
        ApiResponse<Void> create(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success();
        }

        @GetMapping("/test")
        ApiResponse<Map<String, String>> get(@RequestParam String query) {
            return ApiResponse.success(Map.of("query", query));
        }

        @GetMapping("/forbidden")
        ApiResponse<Void> forbidden() {
            throw new NotReviewOwnerException();
        }
    }

    record TestRequest(
            @NotBlank(message = "이름을 입력해주세요.") String name
    ) {
    }
}

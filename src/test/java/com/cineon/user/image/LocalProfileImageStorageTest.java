package com.cineon.user.image;

import com.cineon.user.exception.ProfileImageException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class LocalProfileImageStorageTest {
    @TempDir Path tempDir;

    @Test @DisplayName("프로필 이미지를 저장하고 URL을 만든 뒤 삭제한다")
    void lifecycle() {
        LocalProfileImageStorage storage = new LocalProfileImageStorage(tempDir.toString());
        String key = storage.upload(new MockMultipartFile("file", "profile.png", "image/png", new byte[]{1, 2}));
        assertThat(key).endsWith(".png");
        assertThat(Files.exists(tempDir.resolve(key))).isTrue();
        assertThat(storage.getUrl(key)).isEqualTo("/images/" + key);
        storage.delete(key);
        assertThat(Files.exists(tempDir.resolve(key))).isFalse();
    }

    @Test @DisplayName("확장자가 없는 파일은 거절하고 빈 이미지 키는 무시한다")
    void validation() {
        LocalProfileImageStorage storage = new LocalProfileImageStorage(tempDir.toString());
        assertThatThrownBy(() -> storage.upload(new MockMultipartFile("file", "profile", "image/png", new byte[]{1})))
                .isInstanceOf(ProfileImageException.class);
        assertThat(storage.getUrl(null)).isNull();
        assertThatCode(() -> storage.delete(" ")).doesNotThrowAnyException();
    }

    @Test @DisplayName("이미지 키의 경로 요소를 제거해 업로드 폴더 밖의 파일을 삭제하지 않는다")
    void sanitizeKey() {
        LocalProfileImageStorage storage = new LocalProfileImageStorage(tempDir.toString());
        assertThat(storage.getUrl("../../image.png")).isEqualTo("/images/image.png");
    }
}

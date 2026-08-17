package com.cineon.user.image;

import com.cineon.user.exception.ProfileImageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.URL;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3ProfileImageStorageTest {
    @Mock S3Client s3Client;
    @Mock S3Presigner presigner;
    S3ProfileImageStorage storage;

    @BeforeEach void setUp() {
        storage = new S3ProfileImageStorage(s3Client, presigner, "bucket");
    }

    @Test @DisplayName("허용된 이미지 확장자를 소문자로 정규화해 S3에 업로드한다")
    void upload() {
        var file = new MockMultipartFile("file", "profile.PNG", "image/png", new byte[]{1, 2});
        String key = storage.upload(file);
        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(key).startsWith("profile-images/").endsWith(".png");
        assertThat(captor.getValue().bucket()).isEqualTo("bucket");
        assertThat(captor.getValue().key()).isEqualTo(key);
        assertThat(captor.getValue().contentType()).isEqualTo("image/png");
    }

    @Test @DisplayName("확장자가 없거나 허용되지 않은 파일은 업로드하지 않는다")
    void rejectInvalidExtension() {
        assertThatThrownBy(() -> storage.upload(new MockMultipartFile("file", "profile", "image/png", new byte[]{1})))
                .isInstanceOf(ProfileImageException.class);
        assertThatThrownBy(() -> storage.upload(new MockMultipartFile("file", "profile.exe", "x", new byte[]{1})))
                .isInstanceOf(ProfileImageException.class);
        verifyNoInteractions(s3Client);
    }

    @Test @DisplayName("S3 업로드와 삭제 실패를 프로필 이미지 예외로 변환한다")
    void sdkFailures() {
        doThrow(SdkClientException.create("failed")).when(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        assertThatThrownBy(() -> storage.upload(new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1})))
                .isInstanceOf(ProfileImageException.class);

        doThrow(SdkClientException.create("failed")).when(s3Client).deleteObject(any(DeleteObjectRequest.class));
        assertThatThrownBy(() -> storage.delete("profile-images/a.jpg"))
                .isInstanceOf(ProfileImageException.class);
    }

    @Test @DisplayName("이미지 키로 10분 유효한 presigned URL을 생성한다")
    void getUrl() throws Exception {
        PresignedGetObjectRequest signed = mock(PresignedGetObjectRequest.class);
        when(signed.url()).thenReturn(new URL("https://cdn.example.com/image"));
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(signed);
        assertThat(storage.getUrl("profile-images/a.jpg")).isEqualTo("https://cdn.example.com/image");
        ArgumentCaptor<GetObjectPresignRequest> captor = ArgumentCaptor.forClass(GetObjectPresignRequest.class);
        verify(presigner).presignGetObject(captor.capture());
        assertThat(captor.getValue().signatureDuration()).hasMinutes(10);
        assertThat(captor.getValue().getObjectRequest().key()).isEqualTo("profile-images/a.jpg");
    }

    @Test @DisplayName("빈 이미지 키의 조회와 삭제는 외부 SDK를 호출하지 않는다")
    void blankKey() {
        assertThat(storage.getUrl(" ")).isNull();
        storage.delete(null);
        verifyNoInteractions(s3Client, presigner);
    }
}

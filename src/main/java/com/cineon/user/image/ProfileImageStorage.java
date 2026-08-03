package com.cineon.user.image;

import org.springframework.web.multipart.MultipartFile;

public interface ProfileImageStorage {

    String upload(MultipartFile file);

    void delete(String imageKey);

    String getUrl(String imageKey);
}
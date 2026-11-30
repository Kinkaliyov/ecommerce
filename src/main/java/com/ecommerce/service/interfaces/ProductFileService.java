package com.ecommerce.service.interfaces;

import org.springframework.web.multipart.MultipartFile;

public interface ProductFileService {
    String uploadImage(Long productId, MultipartFile file, String username);
    byte[] getImage(Long productId);
    void deleteImage(Long productId, String username);
}
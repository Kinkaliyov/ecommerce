package com.ecommerce.service.impl;

import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.entity.enums.Role;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.interfaces.ProductFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductFileServiceImpl implements ProductFileService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Override
    @Transactional
    public String uploadImage(Long productId, MultipartFile file, String username) {
        Product product = findProduct(productId);
        User user = findUser(username);
        assertOwnerOrAdmin(product, user);

        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPG, JPEG, and PNG files are allowed");
        }

        try {
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            if (product.getImageUrl() != null) {
                Files.deleteIfExists(uploadPath.resolve(product.getImageUrl()));
            }

            String extension = Objects.requireNonNull(file.getOriginalFilename()).substring(file.getOriginalFilename().lastIndexOf("."));
            String fileName = UUID.randomUUID().toString() + extension;

            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            product.setImageUrl(fileName);
            productRepository.save(product);

            return fileName;

        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save file", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getImage(Long productId) {
        Product product = findProduct(productId);
        if (product.getImageUrl() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found for this product");
        }

        try {
            Path filePath = Paths.get(uploadDir).resolve(product.getImageUrl());
            if (!Files.exists(filePath)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image file not found on disk");
            }
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read file", e);
        }
    }

    @Override
    @Transactional
    public void deleteImage(Long productId, String username) {
        Product product = findProduct(productId);
        User user = findUser(username);
        assertOwnerOrAdmin(product, user);

        if (product.getImageUrl() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found for this product");
        }

        try {
            Path filePath = Paths.get(uploadDir).resolve(product.getImageUrl());
            Files.deleteIfExists(filePath);
            product.setImageUrl(null);
            productRepository.save(product);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete file", e);
        }
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void assertOwnerOrAdmin(Product product, User user) {
        if (user.getRole() == Role.ADMIN) return;
        if (!product.getSeller().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage your own products");
        }
    }
}
package com.ubaid.Jailer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class ImageUrlService {

    public CompletableFuture<String> validateAndProcessImageUrl(String imageUrl) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Validating image URL: {}", imageUrl);

                if (imageUrl == null || imageUrl.trim().isEmpty()) {
                    throw new IllegalArgumentException("Image URL cannot be empty");
                }

                // Basic URL validation
                new URL(imageUrl);

                // You can add more validation here like:
                // - Check if URL is accessible
                // - Validate image format
                // - Check image size, etc.

                log.info("Image URL validated successfully: {}", imageUrl);
                return imageUrl.trim();

            } catch (Exception e) {
                log.error("Failed to validate image URL: {}", imageUrl, e);
                throw new RuntimeException("Invalid image URL: " + e.getMessage(), e);
            }
        });
    }

    public boolean isValidImageUrl(String imageUrl) {
        try {
            if (imageUrl == null || imageUrl.trim().isEmpty()) {
                return false;
            }

            // Basic URL validation
            new URL(imageUrl);

            // Check if URL ends with common image extensions
            String lowerUrl = imageUrl.toLowerCase();
            return lowerUrl.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp)(\\?.*)?$");

        } catch (Exception e) {
            log.debug("Invalid image URL: {}", imageUrl);
            return false;
        }
    }

    public String getImageUrlOrDefault(String imageUrl, String defaultUrl) {
        if (isValidImageUrl(imageUrl)) {
            return imageUrl;
        }
        return defaultUrl != null ? defaultUrl : "https://via.placeholder.com/150x150?text=No+Image";
    }
}

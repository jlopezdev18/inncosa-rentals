package com.inncosa.rentals.photos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.photos")
public record PhotoStorageProperties(String endpoint, String publicEndpoint, String bucket,
        String region, String accessKey, String secretKey, boolean pathStyle) { }

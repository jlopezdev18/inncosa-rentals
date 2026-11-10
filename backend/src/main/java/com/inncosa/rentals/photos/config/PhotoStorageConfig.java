package com.inncosa.rentals.photos.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@EnableConfigurationProperties(PhotoStorageProperties.class)
public class PhotoStorageConfig {
    @Bean
    S3Client photoS3Client(PhotoStorageProperties properties) {
        var builder = S3Client.builder().region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(5)).socketTimeout(Duration.ofSeconds(15)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(properties.pathStyle()).build())
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(30)));
        if (hasEndpoint(properties)) builder.endpointOverride(URI.create(properties.endpoint()));
        return builder.build();
    }

    @Bean
    S3Presigner photoPresigner(PhotoStorageProperties properties) {
        var builder = S3Presigner.builder().region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(properties.pathStyle()).build());
        String endpoint = properties.publicEndpoint();
        if (endpoint == null || endpoint.isBlank()) endpoint = properties.endpoint();
        if (endpoint != null && !endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint));
        return builder.build();
    }

    private AwsCredentialsProvider credentials(PhotoStorageProperties properties) {
        // Static development credentials must never replace the AWS role's credential chain.
        return hasEndpoint(properties)
                ? StaticCredentialsProvider.create(AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()))
                : DefaultCredentialsProvider.builder().build();
    }

    private boolean hasEndpoint(PhotoStorageProperties properties) {
        return properties.endpoint() != null && !properties.endpoint().isBlank();
    }
}

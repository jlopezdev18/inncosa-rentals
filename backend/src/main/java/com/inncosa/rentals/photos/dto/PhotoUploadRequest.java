package com.inncosa.rentals.photos.dto;

import com.inncosa.rentals.photos.domain.PhotoType;
import jakarta.validation.constraints.*;
import java.util.UUID;

public record PhotoUploadRequest(@NotNull UUID requestId, @NotBlank String contentType,
        @Min(1) @Max(2097152) long fileSize, PhotoType photoType) { }

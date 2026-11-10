package com.inncosa.rentals.photos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inncosa.rentals.photos.domain.*;
import com.inncosa.rentals.photos.dto.PhotoUploadRequest;
import com.inncosa.rentals.photos.service.PhotoImageValidator;
import com.inncosa.rentals.photos.storage.StoredPhoto;
import com.inncosa.rentals.shared.error.BadRequestException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PhotoImageValidatorTest {
    private final PhotoImageValidator validator = new PhotoImageValidator();

    @ParameterizedTest
    @ValueSource(strings = {"image/jpeg", "image/png", "image/webp"})
    void declaredFormatsAcceptTheTwoMegabyteBoundary(String contentType) {
        assertThatCode(() -> validator.validateDeclaration(contentType, 2 * 1024 * 1024)).doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validateDeclaration(contentType, 2 * 1024 * 1024 + 1))
                .isInstanceOf(BadRequestException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"png", "jpeg"})
    void acceptsDecodablePngAndJpegAtTheDimensionBoundary(String format) throws Exception {
        byte[] image = image(format, 1600, 1);
        String contentType = "image/" + format;
        assertThatCode(() -> validator.validate(photo(contentType, image.length), stored(contentType, image)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsExcessHeightAsWellAsExcessWidthBeforeDecoding() throws Exception {
        byte[] image = image("png", 1, 1601);
        assertThatThrownBy(() -> validator.validate(photo("image/png", image.length), stored("image/png", image)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsChangedObjectContentTypeEvenWhenBytesDecode() throws Exception {
        byte[] image = image("png", 8, 8);
        assertThatThrownBy(() -> validator.validate(photo("image/png", image.length), stored("image/jpeg", image)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void decodesRealWebpProducedByABrowser() {
        byte[] image = Base64.getDecoder().decode(
                "UklGRh4CAABXRUJQVlA4WAoAAAAgAAAAAQAAAQAASUNDUMgBAAAAAAHIAAAAAAQwAABtbnRyUkdCIFhZWiAH4AABAAEAAAAAAABhY3NwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQAA9tYAAQAAAADTLQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAlkZXNjAAAA8AAAACRyWFlaAAABFAAAABRnWFlaAAABKAAAABRiWFlaAAABPAAAABR3dHB0AAABUAAAABRyVFJDAAABZAAAAChnVFJDAAABZAAAAChiVFJDAAABZAAAAChjcHJ0AAABjAAAADxtbHVjAAAAAAAAAAEAAAAMZW5VUwAAAAgAAAAcAHMAUgBHAEJYWVogAAAAAAAAb6IAADj1AAADkFhZWiAAAAAAAABimQAAt4UAABjaWFlaIAAAAAAAACSgAAAPhAAAts9YWVogAAAAAAAA9tYAAQAAAADTLXBhcmEAAAAAAAQAAAACZmYAAPKnAAANWQAAE9AAAApbAAAAAAAAAABtbHVjAAAAAAAAAAEAAAAMZW5VUwAAACAAAAAcAEcAbwBvAGcAbABlACAASQBuAGMALgAgADIAMAAxADZWUDggMAAAANABAJ0BKgIAAgABQCYloAJ0ugH4AAOwAP7y63/82BXNc+/3/9Lg/S4P0uD/0pAAAA==");
        assertThatCode(() -> validator.validate(photo("image/webp", image.length), stored("image/webp", image)))
                .doesNotThrowAnyException();
    }

    private static Photo photo(String contentType, long size) {
        return Photo.pending(new PhotoContext(UUID.randomUUID(), null, null, PhotoType.EQUIPMENT),
                new PhotoUploadRequest(UUID.randomUUID(), contentType, size, null),
                new PhotoAuthor("system", Instant.parse("2026-11-06T12:00:00Z")));
    }

    private static StoredPhoto stored(String contentType, byte[] image) { return new StoredPhoto(image, contentType, "etag"); }

    private static byte[] image(String format, int width, int height) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        assertThat(ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, bytes)).isTrue();
        return bytes.toByteArray();
    }
}

package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.photos.domain.Photo;
import com.inncosa.rentals.photos.storage.StoredPhoto;
import com.inncosa.rentals.shared.error.BadRequestException;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.stereotype.Component;

@Component
public class PhotoImageValidator {
    public static final int MAX_FILE_SIZE = 2 * 1024 * 1024;
    private static final Map<String, String> FORMATS = Map.of(
            "JPEG", "image/jpeg", "JPG", "image/jpeg", "PNG", "image/png", "WEBP", "image/webp");

    public void validateDeclaration(String contentType, long size) {
        if (!FORMATS.containsValue(contentType) || size < 1 || size > MAX_FILE_SIZE) {
            throw invalid("Usa JPEG, PNG o WebP de hasta 2 MB después de optimizar");
        }
    }

    public void validate(Photo photo, StoredPhoto stored) {
        if (stored.bytes().length != photo.getFileSize() || !photo.getContentType().equals(stored.contentType())) {
            throw invalid("El tamaño o formato del archivo no coincide con la solicitud");
        }
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(stored.bytes()))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid("El archivo no es una imagen válida");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String actualType = FORMATS.get(reader.getFormatName().toUpperCase(Locale.ROOT));
                if (!photo.getContentType().equals(actualType)) throw invalid("El contenido no coincide con el formato declarado");
                // Check dimensions before decoding to bound memory even for compressed image bombs.
                if (reader.getWidth(0) > 1600 || reader.getHeight(0) > 1600) {
                    throw invalid("La fotografía debe tener un máximo de 1600 px por lado");
                }
                if (reader.read(0) == null) throw invalid("La imagen no se puede decodificar");
            } finally { reader.dispose(); }
        } catch (IOException | IllegalArgumentException exception) {
            throw invalid("La fotografía está dañada o no se puede decodificar");
        }
    }

    private BadRequestException invalid(String message) { return new BadRequestException(message); }
}

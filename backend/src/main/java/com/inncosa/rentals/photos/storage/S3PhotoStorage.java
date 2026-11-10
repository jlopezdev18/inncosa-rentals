package com.inncosa.rentals.photos.storage;

import com.inncosa.rentals.photos.config.PhotoStorageProperties;
import com.inncosa.rentals.photos.service.PhotoImageValidator;
import com.inncosa.rentals.shared.error.*;
import java.io.IOException;
import java.time.*;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Component
public class S3PhotoStorage implements PhotoStorage {
    private static final Duration URL_DURATION = Duration.ofMinutes(5);
    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;

    public S3PhotoStorage(S3Client client, S3Presigner presigner, PhotoStorageProperties properties) {
        this.client = client;
        this.presigner = presigner;
        this.bucket = properties.bucket();
    }

    public SignedPhotoUrl signUpload(String key, String contentType) {
        try {
            var signed = presigner.presignPutObject(request -> request.signatureDuration(URL_DURATION)
                    .putObjectRequest(object -> object.bucket(bucket).key(key).contentType(contentType)));
            return new SignedPhotoUrl(signed.url().toString(), signed.expiration());
        } catch (SdkException exception) { throw new PhotoStorageException(); }
    }

    public SignedPhotoUrl signRead(String key) {
        try {
            var signed = presigner.presignGetObject(request -> request.signatureDuration(URL_DURATION)
                    .getObjectRequest(object -> object.bucket(bucket).key(key).responseCacheControl("no-store")));
            return new SignedPhotoUrl(signed.url().toString(), signed.expiration());
        } catch (SdkException exception) { throw new PhotoStorageException(); }
    }

    public StoredPhoto read(String key) {
        try (var stream = client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build())) {
            if (stream.response().contentLength() > PhotoImageValidator.MAX_FILE_SIZE) {
                throw new BadRequestException("La fotografía supera 2 MB");
            }
            byte[] bytes = stream.readNBytes(PhotoImageValidator.MAX_FILE_SIZE + 1);
            if (bytes.length > PhotoImageValidator.MAX_FILE_SIZE) throw new BadRequestException("La fotografía supera 2 MB");
            return new StoredPhoto(bytes, stream.response().contentType(), stream.response().eTag());
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) throw new ConflictException("Primero sube el archivo de la fotografía");
            throw new PhotoStorageException();
        } catch (SdkException | IOException exception) { throw new PhotoStorageException(); }
    }

    public void promote(String source, String destination, StoredPhoto stored) {
        try {
            client.copyObject(CopyObjectRequest.builder().sourceBucket(bucket).sourceKey(source)
                    .destinationBucket(bucket).destinationKey(destination).copySourceIfMatch(stored.etag())
                    .cacheControl("no-store").metadataDirective(MetadataDirective.REPLACE)
                    .contentType(stored.contentType()).build());
        } catch (S3Exception exception) {
            if (exception.statusCode() == 412) throw new ConflictException("El archivo cambió durante la confirmación. Intenta de nuevo.");
            throw new PhotoStorageException();
        } catch (SdkException exception) { throw new PhotoStorageException(); }
    }

    public void delete(String key) {
        try { client.deleteObject(request -> request.bucket(bucket).key(key)); }
        catch (SdkException exception) { throw new PhotoStorageException(); }
    }
}

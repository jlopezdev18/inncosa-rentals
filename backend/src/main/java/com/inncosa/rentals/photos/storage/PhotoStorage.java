package com.inncosa.rentals.photos.storage;

public interface PhotoStorage {
    SignedPhotoUrl signUpload(String key, String contentType);
    SignedPhotoUrl signRead(String key);
    StoredPhoto read(String key);
    void promote(String source, String destination, StoredPhoto stored);
    void delete(String key);
}

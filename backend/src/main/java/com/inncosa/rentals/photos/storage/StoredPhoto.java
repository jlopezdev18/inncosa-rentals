package com.inncosa.rentals.photos.storage;

public record StoredPhoto(byte[] bytes, String contentType, String etag) { }

package com.inncosa.rentals.photos.storage;

public class PhotoStorageException extends RuntimeException {
    public PhotoStorageException() { super("No pudimos acceder al almacenamiento. Intenta de nuevo."); }
}

package com.inncosa.rentals.photos;

import com.inncosa.rentals.photos.storage.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class PhotoStorageFailureConfiguration {
    @Bean
    @Primary
    ControlledPhotoStorage controlledPhotoStorage(S3PhotoStorage delegate) { return new ControlledPhotoStorage(delegate); }

    static class ControlledPhotoStorage implements PhotoStorage {
        private final S3PhotoStorage delegate;
        private final AtomicBoolean failAfterPromotion = new AtomicBoolean();
        private volatile String blockedDelete;
        private volatile String failedDestination;

        ControlledPhotoStorage(S3PhotoStorage delegate) { this.delegate = delegate; }

        void reset() { blockedDelete = null; failedDestination = null; failAfterPromotion.set(false); }
        void blockDelete(String key) { blockedDelete = key; }
        void failAfterNextPromotion() { failAfterPromotion.set(true); }
        String failedDestination() { return failedDestination; }

        public SignedPhotoUrl signUpload(String key, String contentType) { return delegate.signUpload(key, contentType); }
        public SignedPhotoUrl signRead(String key) { return delegate.signRead(key); }
        public StoredPhoto read(String key) { return delegate.read(key); }

        public void promote(String source, String destination, StoredPhoto stored) {
            delegate.promote(source, destination, stored);
            // Fail after the real MinIO copy to exercise compensation of an already-created object.
            if (failAfterPromotion.getAndSet(false)) {
                failedDestination = destination;
                throw new PhotoStorageException();
            }
        }

        public void delete(String key) {
            if (key.equals(blockedDelete)) throw new PhotoStorageException();
            delegate.delete(key);
        }
    }
}

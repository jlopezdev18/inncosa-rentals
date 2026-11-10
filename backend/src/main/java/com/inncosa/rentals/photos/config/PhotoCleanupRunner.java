package com.inncosa.rentals.photos.config;

import com.inncosa.rentals.photos.service.PhotoCleanupService;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.photos.cleanup-only", havingValue = "true")
public class PhotoCleanupRunner implements ApplicationRunner {
    private final PhotoCleanupService cleanup;
    private final ConfigurableApplicationContext context;

    public PhotoCleanupRunner(PhotoCleanupService cleanup, ConfigurableApplicationContext context) {
        this.cleanup = cleanup;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        try { cleanup.candidates().forEach(cleanup::clean); }
        finally { context.close(); }
    }
}

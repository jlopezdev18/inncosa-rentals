package com.inncosa.rentals.photos.controller;

import com.inncosa.rentals.photos.dto.*;
import com.inncosa.rentals.photos.service.*;
import com.inncosa.rentals.photos.storage.SignedPhotoUrl;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PhotoController {
    private final PhotoSessionService sessions;
    private final PhotoConfirmationService confirmations;
    private final PhotoQueryService queries;

    public PhotoController(PhotoSessionService sessions, PhotoConfirmationService confirmations, PhotoQueryService queries) {
        this.sessions = sessions;
        this.confirmations = confirmations;
        this.queries = queries;
    }

    @PostMapping("/equipment/{equipmentId}/photos/uploads")
    public ResponseEntity<PhotoUploadResponse> equipmentUpload(@PathVariable UUID equipmentId, @Valid @RequestBody PhotoUploadRequest request) {
        return privateResponse(HttpStatus.CREATED, sessions.equipment(equipmentId, request));
    }

    @GetMapping("/equipment/{equipmentId}/photos")
    public ResponseEntity<List<PhotoResponse>> equipmentPhotos(@PathVariable UUID equipmentId) {
        return privateResponse(HttpStatus.OK, queries.equipment(equipmentId));
    }

    @PostMapping("/rentals/{rentalId}/items/{itemId}/photos/uploads")
    public ResponseEntity<PhotoUploadResponse> rentalUpload(@PathVariable UUID rentalId, @PathVariable UUID itemId,
            @Valid @RequestBody PhotoUploadRequest request) {
        return privateResponse(HttpStatus.CREATED, sessions.rental(rentalId, itemId, request));
    }

    @GetMapping("/rentals/{rentalId}/items/{itemId}/photos")
    public ResponseEntity<List<PhotoResponse>> rentalPhotos(@PathVariable UUID rentalId, @PathVariable UUID itemId) {
        return privateResponse(HttpStatus.OK, queries.rental(rentalId, itemId));
    }

    @PostMapping("/photos/{photoId}/confirm")
    public ResponseEntity<PhotoResponse> confirm(@PathVariable UUID photoId) {
        return privateResponse(HttpStatus.OK, confirmations.confirm(photoId));
    }

    @GetMapping("/photos/{photoId}/read-url")
    public ResponseEntity<SignedPhotoUrl> read(@PathVariable UUID photoId) {
        return privateResponse(HttpStatus.OK, queries.read(photoId));
    }

    private <T> ResponseEntity<T> privateResponse(HttpStatus status, T body) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(body);
    }
}

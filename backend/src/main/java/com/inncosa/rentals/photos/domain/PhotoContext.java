package com.inncosa.rentals.photos.domain;

import java.util.UUID;

public record PhotoContext(UUID equipmentId, UUID rentalId, UUID rentalItemId, PhotoType photoType) { }

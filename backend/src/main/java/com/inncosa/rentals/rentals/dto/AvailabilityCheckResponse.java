package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.availability.dto.AvailabilityConflict;
import java.util.List;

/** Empty {@code conflicts} means the items could be reserved right now. */
public record AvailabilityCheckResponse(List<AvailabilityConflict> conflicts) { }

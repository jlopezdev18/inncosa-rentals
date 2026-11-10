package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.photos.domain.*;
import com.inncosa.rentals.photos.dto.PhotoResponse;
import com.inncosa.rentals.photos.repository.PhotoRepository;
import com.inncosa.rentals.photos.storage.*;
import com.inncosa.rentals.rentals.repository.RentalItemRepository;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PhotoQueryService {
    private final PhotoRepository photos;
    private final EquipmentRepository equipment;
    private final RentalItemRepository items;
    private final PhotoStorage storage;

    public PhotoQueryService(PhotoRepository photos, EquipmentRepository equipment, RentalItemRepository items, PhotoStorage storage) {
        this.photos = photos;
        this.equipment = equipment;
        this.items = items;
        this.storage = storage;
    }

    public List<PhotoResponse> equipment(UUID id) {
        if (!equipment.existsById(id)) throw missing();
        return photos.findByEquipmentIdAndPhotoTypeAndStatus(id, PhotoType.EQUIPMENT, PhotoStatus.READY)
                .stream().map(PhotoResponse::from).toList();
    }

    public List<PhotoResponse> rental(UUID rentalId, UUID itemId) {
        var item = items.findById(itemId).orElseThrow(this::missing);
        if (!item.getRentalId().equals(rentalId)) throw missing();
        return photos.findByRentalItemIdAndStatusOrderByConfirmedAtAscIdAsc(itemId, PhotoStatus.READY)
                .stream().map(PhotoResponse::from).toList();
    }

    public SignedPhotoUrl read(UUID id) {
        var photo = photos.findById(id).filter(candidate -> candidate.getStatus() == PhotoStatus.READY)
                .orElseThrow(this::missing);
        return storage.signRead(photo.getObjectKey());
    }

    private ResourceNotFoundException missing() { return new ResourceNotFoundException("La fotografía o su contexto no existe"); }
}

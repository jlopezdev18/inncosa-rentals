package com.inncosa.rentals.rentals.service;
import com.inncosa.rentals.rentals.domain.*;
import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.repository.*;
import com.inncosa.rentals.rentals.domain.RentalItem;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.shared.error.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RentalNoteService {
    private final RentalNoteRepository notes;
    private final RentalRepository owners;
    
    private final AuditService audit;
    private final Clock clock;
    public RentalNoteService(RentalNoteRepository notes, RentalRepository owners,
            AuditService audit, Clock clock) {
        this.notes = notes;
        this.owners = owners;
        
        this.audit = audit;
        this.clock = clock;
    }
    @Transactional(readOnly = true)
    public List<RentalNoteResponse> list(UUID ownerId) {
        requireOwner(ownerId);
        return notes.findAllByRentalIdOrderByEventDateDescCreatedAtDescIdDesc(ownerId).stream().map(RentalNoteResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public RentalNoteResponse find(UUID ownerId, UUID noteId) {
        requireOwner(ownerId);
        return RentalNoteResponse.from(get(ownerId, noteId));
    }
    @Transactional
    public RentalNoteResponse create(UUID ownerId, RentalNoteCreateRequest request) {
        var owner = owners.findForUpdate(ownerId).orElseThrow(this::missing);
        String fingerprint = RentalNote.fingerprint(request.description(), request.eventDate(), request.rentalItemId());
        var existing = notes.findByRentalIdAndRequestId(ownerId, request.requestId());
        if (existing.isPresent()) {
            if (!existing.get().matchesCreation(fingerprint)) throw new ConflictException("La solicitud ya fue usada con otros datos de nota");
            return RentalNoteResponse.from(existing.get());
        }
        RentalItem item = request.rentalItemId() == null ? null : owner.getItems().stream()
                .filter(value -> value.getId().equals(request.rentalItemId())).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("La máquina no pertenece a esta renta"));
        var note = new RentalNote(ownerId, item, request.requestId(), request.description(), request.eventDate(),
                clock.instant().truncatedTo(ChronoUnit.MICROS), CurrentActor.name());
        notes.saveAndFlush(note);
        audit.record(AuditAction.CREATE, AuditEntityType.RENTAL_NOTE, note.getId(),
                note.getEquipmentId(), ownerId, new AuditSnapshot(), note.snapshot());
        return RentalNoteResponse.from(note);
    }
    @Transactional
    public RentalNoteResponse update(UUID ownerId, UUID noteId, RentalNoteUpdateRequest request) {
        owners.findForUpdate(ownerId).orElseThrow(this::missing);
        var note = get(ownerId, noteId);
        if (!Objects.equals(request.version(), note.getVersion())) throw new ConflictException("La nota cambió. Recarga la versión vigente antes de guardar");
        var previous = note.snapshot();
        if (note.getDescription().equals(request.description()) && note.getEventDate().equals(request.eventDate())
                ) return RentalNoteResponse.from(note);
        note.update(request.description(), request.eventDate(), 
                clock.instant().truncatedTo(ChronoUnit.MICROS), CurrentActor.name());
        notes.flush();
        audit.record(AuditAction.UPDATE, AuditEntityType.RENTAL_NOTE, note.getId(),
                note.getEquipmentId(), ownerId, previous, note.snapshot());
        return RentalNoteResponse.from(note);
    }
    private void requireOwner(UUID id) { if (!owners.existsById(id)) throw missing(); }
    private ResourceNotFoundException missing() { return new ResourceNotFoundException("La renta no existe"); }
    private RentalNote get(UUID ownerId, UUID noteId) {
        return notes.findByIdAndRentalId(noteId, ownerId).orElseThrow(() -> new ResourceNotFoundException("La nota no existe para esta renta"));
    }
}

package com.inncosa.rentals.equipment.service;
import com.inncosa.rentals.equipment.domain.*;
import com.inncosa.rentals.equipment.dto.*;
import com.inncosa.rentals.equipment.repository.*;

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
public class EquipmentNoteService {
    private final EquipmentNoteRepository notes;
    private final EquipmentRepository owners;
    private final EquipmentLockService locks;
    private final AuditService audit;
    private final Clock clock;
    public EquipmentNoteService(EquipmentNoteRepository notes, EquipmentRepository owners,
            EquipmentLockService locks, AuditService audit, Clock clock) {
        this.notes = notes;
        this.owners = owners;
        this.locks = locks;
        this.audit = audit;
        this.clock = clock;
    }
    @Transactional(readOnly = true)
    public List<EquipmentNoteResponse> list(UUID ownerId) {
        requireOwner(ownerId);
        return notes.findAllByEquipmentIdOrderByEventDateDescCreatedAtDescIdDesc(ownerId).stream().map(EquipmentNoteResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public EquipmentNoteResponse find(UUID ownerId, UUID noteId) {
        requireOwner(ownerId);
        return EquipmentNoteResponse.from(get(ownerId, noteId));
    }
    @Transactional
    public EquipmentNoteResponse create(UUID ownerId, EquipmentNoteCreateRequest request) {
        locks.lockAll(List.of(ownerId));
        String fingerprint = EquipmentNote.fingerprint(request.description(), request.eventDate(), request.noteType());
        var existing = notes.findByEquipmentIdAndRequestId(ownerId, request.requestId());
        if (existing.isPresent()) {
            if (!existing.get().matchesCreation(fingerprint)) throw new ConflictException("La solicitud ya fue usada con otros datos de nota");
            return EquipmentNoteResponse.from(existing.get());
        }
        
        var note = new EquipmentNote(ownerId, request.requestId(), request.description(), request.eventDate(),
                request.noteType(), clock.instant().truncatedTo(ChronoUnit.MICROS), CurrentActor.name());
        notes.saveAndFlush(note);
        audit.record(AuditAction.CREATE, AuditEntityType.EQUIPMENT_NOTE, note.getId(),
                ownerId, null, new AuditSnapshot(), note.snapshot());
        return EquipmentNoteResponse.from(note);
    }
    @Transactional
    public EquipmentNoteResponse update(UUID ownerId, UUID noteId, EquipmentNoteUpdateRequest request) {
        locks.lockAll(List.of(ownerId));
        var note = get(ownerId, noteId);
        if (!Objects.equals(request.version(), note.getVersion())) throw new ConflictException("La nota cambió. Recarga la versión vigente antes de guardar");
        var previous = note.snapshot();
        if (note.getDescription().equals(request.description()) && note.getEventDate().equals(request.eventDate())
                && note.getNoteType() == request.noteType()) return EquipmentNoteResponse.from(note);
        note.update(request.description(), request.eventDate(), request.noteType(), 
                clock.instant().truncatedTo(ChronoUnit.MICROS), CurrentActor.name());
        notes.flush();
        audit.record(AuditAction.UPDATE, AuditEntityType.EQUIPMENT_NOTE, note.getId(),
                ownerId, null, previous, note.snapshot());
        return EquipmentNoteResponse.from(note);
    }
    private void requireOwner(UUID id) { if (!owners.existsById(id)) throw missing(); }
    private ResourceNotFoundException missing() { return new ResourceNotFoundException("La máquina no existe"); }
    private EquipmentNote get(UUID ownerId, UUID noteId) {
        return notes.findByIdAndEquipmentId(noteId, ownerId).orElseThrow(() -> new ResourceNotFoundException("La nota no existe para esta máquina"));
    }
}

package com.inncosa.rentals.calendar.controller;

import static com.inncosa.rentals.calendar.dto.CalendarDtos.*;
import com.inncosa.rentals.calendar.service.CalendarService;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/calendar")
public class CalendarController {
    private final CalendarService service;
    public CalendarController(CalendarService service) { this.service = service; }
    @GetMapping
    public Response calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID equipmentId,
            @RequestParam(required = false) Set<EventType> types,
            @RequestParam(required = false) RentalStatus status) {
        return service.calendar(from, to, equipmentId, types, status);
    }
}

package com.inncosa.rentals.reports.controller;

import static com.inncosa.rentals.reports.dto.ReportDtos.*;

import com.inncosa.rentals.reports.dto.ReportPage;
import com.inncosa.rentals.reports.service.ReportService;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) { this.service = service; }

    @GetMapping("/equipment")
    public ReportPage<EquipmentRow, EquipmentSummary> equipment(@RequestParam EquipmentCategory category,
            @RequestParam(defaultValue = "3") int days, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.equipment(category, days, page, size);
    }

    @GetMapping("/rentals-by-client")
    public ReportPage<RentalRow, RentalSummary> rentals(@RequestParam UUID clientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.rentalsByClient(clientId, page, size);
    }

    @GetMapping("/pending-balances")
    public ReportPage<RentalRow, RentalSummary> balances(@RequestParam(required = false) UUID clientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.pendingBalances(clientId, page, size);
    }

    @GetMapping("/received-payments")
    public ReportPage<PaymentRow, PaymentSummary> payments(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID clientId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.receivedPayments(from, to, clientId, page, size);
    }

    @GetMapping("/income")
    public ReportPage<IncomeRow, IncomeSummary> income(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID clientId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.income(from, to, clientId, page, size);
    }
}
